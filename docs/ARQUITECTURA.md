# Arquitectura de AllinEdu

AllinEdu es un sistema de gestión pedagógica para docentes de primaria. El core concentra las reglas del
negocio; la generación de texto y la mascota viven en servicios satélite porque tienen otro ritmo de cambio y
otra dependencia externa (Gemini). La web y la APK comparten el mismo contrato `/api/v1`.

## 1. El nombre: monolito modular hexagonal con servicios satélite

- **Monolito:** un solo backend desplegable. Los módulos comparten proceso, base de datos y despliegue; no hay
  llamadas HTTP entre ellos.
- **Modular:** el código se divide en módulos con fronteras explícitas (`identity`, `school`, `attendance`,
  `planning`, `scheduling`, `closure`, `drafting`, `assistant`). Cada módulo solo expone sus casos de uso.
- **Hexagonal:** dentro de cada módulo, el dominio y la aplicación no conocen Spring ni la base de datos. La
  infraestructura entra y sale por puertos y adaptadores.
- **Servicios satélite:** `llm-gateway` (Spring) y `mascota` (Go) son procesos aparte. El core los llama por
  HTTP, pero ellos no forman parte del núcleo de reglas.

El patrón de un monolito con pocos servicios satélite también se conoce como **«ciudadela»** (The Citadel,
DHH, 2020): una fortaleza central bien defendida y unos puestos avanzados para lo que no conviene meter
dentro.

Referencias: Cockburn 2005 (arquitectura hexagonal), Fowler 2015 («MonolithFirst»), Newman 2019
(«Monolith to Microservices»).

## 2. Vista de despliegue

```
 Web (React)                 APK híbrida
 navegador                   ├─ nativo Compose: pase de lista
                             └─ WebView: semana, unidades, telar, Titus
       │                                  │
       └────────────── HTTPS ─────────────┘
                          ▼
                 Caddy :443  (ÚNICO servicio público)
                          ▼
                 web (Nginx): SPA + proxy /api
                          ▼
                 backend (core Spring Boot)
                 identity · school · attendance · planning
                 scheduling · closure · drafting · assistant
                 shared (transversal)
                    │                 │
                    ▼                 ▼
              PostgreSQL       llm-gateway :8081 ──► Gemini
                                      ▲
                                      │
                                 mascota :8082 (Go)
```

Todo lo que está debajo de Caddy vive en la red privada de Docker. En el VPS solo se abren los puertos
22 (SSH), 80 y 443; Caddy obtiene y renueva el certificado HTTPS automáticamente. PostgreSQL,
`llm-gateway` y `mascota` no se publican a internet.

Huella medida en el VPS (2 vCPU, 1,9 GB de RAM + 2 GB de swap):

| Componente | RAM aproximada | Imagen |
|---|---:|---:|
| backend | 353 MB | 622 MB |
| llm-gateway | 179 MB | 538 MB |
| postgres | 44 MB | — |
| caddy | 13 MB | — |
| web | 9 MB | 102 MB |
| mascota | 4 MB | 22,4 MB |

## 3. Dentro de un módulo

```
com.allinedu.<modulo>/
├── domain/
│   ├── model/        records y enums con las reglas del negocio
│   ├── port/in/      *UseCase: lo que el módulo ofrece
│   └── port/out/     *Port: lo que el módulo necesita
├── application/      *Service: implementa el UseCase, Java puro
└── infrastructure/
    ├── adapter/in/rest/            *Controller, *Request, *Response
    ├── adapter/out/persistence/    *Entity, *JpaRepository, *Adapter
    ├── adapter/out/<otro-modulo>/  adaptador hacia el puerto de otro módulo
    └── config/                     *BeanConfig: crea los services con new
```

Las reglas no son una convención oral: `backend/src/test/java/com/allinedu/ArchitectureTest.java` las
verifica con ArchUnit en cada corrida de tests.

| Regla en `ArchitectureTest` | Qué significa en simple |
|---|---|
| `el_dominio_es_puro` | `domain` no importa Spring, JPA, `application` ni `infrastructure`. |
| `la_aplicacion_no_conoce_frameworks` | `application` no importa Spring ni JPA; los services se crean con `new` en un `*BeanConfig`. |
| `los_modelos_no_son_entidades_jpa` | Las entidades JPA viven solo en `infrastructure.adapter.out.persistence`. |
| `los_services_implementan_un_caso_de_uso` | Todo `*Service` implementa un `*UseCase` de `domain.port.in`. |
| `los_controllers_no_tocan_la_persistencia` | Un controller llama a un caso de uso, nunca a un repositorio o entidad. |
| `el_nucleo_de_un_modulo_no_conoce_otros_modulos` | `domain` y `application` no dependen de otros módulos; lo que necesitan lo piden por un puerto. |
| `los_modulos_se_hablan_por_su_puerto_de_entrada` | La infraestructura de un módulo solo usa `domain.port.in` o `domain.model` de otro. |
| `los_modulos_no_tienen_ciclos` | Los módulos no forman dependencias circulares. |

`shared` es transversal: guarda excepciones de dominio y configuración web común. No es un módulo de negocio.

## 4. Recorrido de un pase de lista

Endpoint: `POST /api/v1/sections/{sectionId}/attendance` (también existe el `GET` para consultar).

1. **`AttendanceController`** (`attendance/infrastructure/adapter/in/rest`) recibe el JWT convertido en
   `AuthenticatedUser` y el `AttendanceRequest`; delega en `AttendanceUseCase`.
2. **`AttendanceUseCase`** (`attendance/domain/port/in`) es el contrato de entrada del módulo.
3. **`AttendanceService`** (`attendance/application`) implementa el caso de uso. Es Java puro; lo crea
   `AttendanceBeanConfig`.
4. El service pide el aula y los estudiantes a **`SectionRosterPort`**. El adaptador
   **`SchoolRosterAdapter`** (`attendance/infrastructure/adapter/out/school`) lo resuelve llamando a
   `SectionAccessUseCase` y `StudentUseCase` del módulo `school`.
5. El service arma el modelo de dominio **`Jornada`** con sus **`Attendance`** y el estado
   `EstadoJornada.CONFIRMADA`; no guarda ni conoce SQL.
6. **`AttendanceRepositoryPort`** (`attendance/domain/port/out`) define el guardado.
   **`AttendancePersistenceAdapter`** lo implementa con `JornadaAsistenciaJpaRepository`,
   `RegistroAsistenciaJpaRepository` y las entidades de las tablas `jornadas_asistencia` y
   `registros_asistencia`. El método de escritura es `@Transactional`.
7. El adaptador devuelve la `Jornada` guardada y el controller la convierte en `AttendanceResponse`.

La regla se ve en el recorrido: las reglas y la validación de la matrícula están en el service; Spring y
JPA aparecen recién en el adaptador de persistencia.

## 5. Recorrido de un mensaje a Titus

Endpoint: `POST /api/v1/assistant/messages` y `DELETE /api/v1/assistant/conversation`.

1. La web (o el WebView de la APK) llama a **`AssistantController`** con el token del docente. El controller
   exige `@PreAuthorize("hasRole('DOCENTE')")` y valida que el mensaje no pase de 1000 caracteres.
2. **`AssistantService`** (`assistant/application`) valida el mensaje y la pantalla contra
   **`AssistantScreen`**. El `conversationId` es `docente-<teacherId>` y del nombre completo solo sale el
   primer nombre.
3. **`MascotaPort`** es el puerto de salida. **`MascotaHttpAdapter`** lo implementa con
   **`MascotaClient`** (`@HttpExchange`) y llama a `POST /v1/chat` de la mascota. Si la mascota falla,
   responde 503 con «Titus está descansando. Intenta en un momento.».
4. **La mascota Go** (`mascota/chat.go`, `persona.go`, `store.go`, `gateway.go`) arma la personalidad fija de
   Titus, guarda los últimos 20 mensajes en memoria y reenvía el historial a `POST /v1/generate` del
   `llm-gateway`, sin esquema de respuesta.
5. **`GenerateController`** y **`GenerationService`** del `llm-gateway` eligen modelo y **`GeminiProvider`**
   habla con Gemini. La respuesta vuelve como texto libre y la mascota la guarda y la devuelve al core.

Datos que salen del core hacia la mascota: la descripción fija de la pantalla (no el texto que manda el
cliente), el primer nombre del docente y el mensaje. El único identificador técnico adicional es
`docente-<teacherId>` para separar conversaciones. Nunca viajan nombres de estudiantes, notas, asistencia,
ids de secciones ni otros datos del aula.

## 6. Decisiones

| Decisión | Por qué | Alternativa descartada |
|---|---|---|
| Monolito modular | Un equipo pequeño, una base y un despliegue; los módulos se separan por código, no por red. | Un microservicio por módulo: más contratos, más latencia y más operación sin necesidad. |
| Un solo core para todos los roles | Docente, familia y dirección usan los mismos datos; separarlos por rol duplicaría tablas y reglas. | Un servicio por rol (docente, familia, dirección). |
| Hexagonal por módulo | Las reglas quedan aisladas y probables sin Spring; los adaptadores se cambian sin tocar el negocio. | Capas globales tipo Clean Architecture, que terminan mezclando módulos. |
| Hexagonal solo donde hay reglas | El Lab 13 lo dice: vale la pena donde el dominio tiene lógica; un CRUD no necesita la ceremonia completa. | Aplicar el patrón a todo, incluso a servicios triviales. |
| `llm-gateway` como capa anticorrupción | El core no conoce Gemini; si cambia el proveedor, cambia un solo servicio (S15). | Llamar a Gemini desde el core y repartir la API key y los reintentos por todo el backend. |
| Mascota en Go | Servicio sin base de datos ni reglas de negocio, con biblioteca estándar; pesa 22,4 MB frente a 538 MB del gateway y usa 4 MB de RAM (Lab 13). | Meter la mascota en el core o hacer otro servicio Spring. |
| La mascota detrás del core | Una sola puerta: el core decide qué contexto sale y la mascota no ve datos de estudiantes. | Exponer la mascota a la web o a internet. |
| App híbrida | El pase de lista es nativo y rápido; el resto reutiliza la web desplegada sin duplicar pantallas. | Reescribir las ~20 pantallas de la web en Kotlin. |
| Imágenes construidas en la laptop | El VPS tiene 2 GB y Gradle no cabe; se suben imágenes ya hechas. | Compilar en el VPS. |

## 7. Deudas conocidas

- **Lecturas cruzadas por SQL.** Varios módulos leen tablas de otro módulo directamente para armar sus
  consultas. Cada tabla tiene un solo módulo que escribe, pero extraer un módulo obligaría a cambiar esas
  lecturas por llamadas HTTP, como propone el Lab 12.
- **Un rol por token.** El JWT lleva un solo rol. Un docente que también sea director no puede tener los dos
  alcances en la misma sesión.
- **Datos iniciales por semilla.** Unidades, secciones y horarios entran por migraciones y semillas; todavía
  no hay una pantalla para crear una unidad desde cero.
- **Historial de la mascota en memoria.** `ConversationStore` vive en el proceso Go: al reiniciar se pierde la
  conversación. La S15 propone Redis para el siguiente paso.
- **Pase de lista sin señal.** El pase de lista nativo todavía consulta la API; el modo offline-first es
  roadmap, no una función de hoy.

## 8. Siguientes pasos

- **Spring Modulith** para verificar límites entre módulos y generar diagramas a partir del código.
- **App nativa offline-first** con Room, WorkManager y Hilt, empezando por el pase de lista sin conexión.
- **Producto familia** (mascota Kuntur) y **dirección** (reportes MVC, Lab 13), reutilizando los datos del
  core.
- **Proveedor de IA compatible con OpenAI** como plan B detrás del `llm-gateway`.

Para la demo, ver [DEMO](DEMO.md). Para el plan y los pasos, ver [PLAN](PLAN.md) y [PLAN2](PLAN2.md).
