# AllinEdu — Plan de trabajo (Trabajo final, semana 16)

Los pasos 9 en adelante están en [docs/PLAN2.md](PLAN2.md).

**Objetivo:** llevar lo que **ya existe** en AllinEdu (`~/Escritorio/Repos/AllinEdu`) a la nueva arquitectura,
demostrando los laboratorios (S06, S07, S10–S13, S15) y la mayor cantidad de funcionalidades de Spring Boot,
**sin sobreingeniería**.

**Lo que no cambia:** la base de datos en **Supabase** (PostgreSQL) con sus migraciones, y la **web en React**
(diseño, flujos y UI/UX). El nuevo backend respeta exactamente el contrato `/api/v1/...` que la web ya consume.

**Lo que cambia:** el backend pasa de *Clean Architecture por capas* a **monolito modular hexagonal**, y la
generación con Gemini sale a un **microservicio `llm-gateway`**.

**Al final (por definir):** director, apoderado, alumno y suscripciones.

---

## Antes y después

```
ANTES (AllinEdu)                               DESPUÉS (AllinEduSb)
backend/ por CAPAS                             backend/ por MÓDULOS, cada uno un hexágono
├── domain/       (todos los modelos)          ├── identity/    login JWT, cuentas, roles
├── application/  (todos los services,         ├── school/      secciones, estudiantes
│                  con @Service y              ├── attendance/  asistencia
│                  TaskExecutor ← Spring       ├── planning/    unidades, sesiones, documento
│                  dentro del negocio)         ├── scheduling/  semana, clases, logro, reacomodo
└── infrastructure/                            ├── drafting/    el telar (borradores, nudos, Mi aula)
    └── ai/Gemini…  (Gemini dentro del core)   ├── closure/     cierre de bimestre
                                               └── shared/
                                               llm-gateway/ ← Gemini como microservicio (S15)
```

```
   web (React, sin cambios) ──HTTP + JWT──►  backend :8080  ──JPA──► Supabase (PostgreSQL)
                                                  │
                                                  │ HTTP (puerto de salida → RestClient)
                                                  ▼
                                          llm-gateway :8081 ──► Gemini (cadena de modelos de respaldo)
```

---

## Decisiones

| Tema | Decisión | Por qué |
|---|---|---|
| Base de datos | Supabase PostgreSQL. **Fuente de verdad: `supabase/migrations/`** (copiada del repo actual). Hibernate `validate` | Ya existe y tiene datos de demo. Sin Flyway: dos fuentes de verdad del esquema serían un error |
| Base de desarrollo | **El Supabase compartido** (perfil `default`, credenciales en `backend/.env`). Postgres en Docker con `aplicar_local.sh` queda como perfil `local` opcional | Decisión del equipo: misma base que el AllinEdu actual |
| Tests de persistencia | **Testcontainers** (`postgres:17`) con las mismas migraciones + `@ServiceConnection`. **Los tests nunca escriben en Supabase** | Probar contra PostgreSQL real sin ensuciar los datos del equipo |
| Secretos | `backend/.env` (ignorado por git), leído con `DotenvEnvironmentPostProcessor` en `shared/infrastructure/config` | El `.env` del equipo escribe los valores entre comillas y un archivo `.properties` las dejaría pegadas al valor; el `EnvironmentPostProcessor` las quita y respeta las variables de entorno reales |
| Login | **JWT con Spring Security OAuth2 Resource Server** (`JwtEncoder` / `JwtDecoder`, HS256) | Mismo contrato que la web; reemplaza `jjwt` y el filtro manual por Spring |
| Nombres en el código | Clases en **inglés** y tablas en español, como en el repo actual (`AGENTS.md`) | Facilita portar el código y respetar el contrato |
| Contrato HTTP | Rutas, JSON y códigos **idénticos** a los actuales | La web se copia tal cual |
| Móvil (Kotlin) | En `mobile/` (app híbrida, Paso 16 de [PLAN2](PLAN2.md)) | Reutiliza la misma API; el pase de lista es nativo y el resto se abre en WebView |
| `teoria/` | Ignorada por git | Material del curso, no es parte del producto |

---

## Spring Boot en AllinEdu: qué se usa y para qué

| Funcionalidad de Spring | Dónde | Problema que resuelve |
|---|---|---|
| **Spring Web MVC** + **Bean Validation** (`@Valid`) | Adaptadores REST | La API y la validación de los DTOs |
| **`@RestControllerAdvice` + `ProblemDetail`** | `shared` | Errores uniformes 400 / 401 / 403 / 404 / 503 |
| **Spring Security** + **OAuth2 Resource Server (JWT)** + `@PreAuthorize` | `identity` y controllers | Login y acceso solo a las secciones propias (Lab 6–7) |
| **CORS** declarativo | `SecurityConfig` | Que la web en Vite llame a la API |
| **Spring Data JPA**: consultas derivadas, `@Query`, proyecciones, `@EntityGraph` | Adaptadores de persistencia | Consultas de la semana, la unidad y el documento sin N+1 |
| **`@Transactional`** | Frontera de los casos de uso (infraestructura) | Pase de lista y reacomodo atómicos |
| **`@ConfigurationProperties`** (records) | `allinedu.jwt`, `allinedu.cors`, `llm.*` | Configuración tipada y validada |
| **Perfiles** (`default` = Supabase, `local` = Docker, `test`) | `application-*.properties` | Cambiar de BD solo con configuración (Lab 11) |
| **Spring Cache** (`@Cacheable`) | Currículo (competencias, capacidades, desempeños) | Datos de referencia que no cambian y se leen en cada sesión |
| **`@Async`** | `drafting` | Preparar la unidad en lote sin bloquear; el avance se guarda en un job en memoria y la web lo consulta (sin eventos de Spring) |
| **RestClient** + **`@Retryable`** (resiliencia nativa de Spring Framework 7) | core → llm-gateway; gateway → Gemini | El adaptador del core usa `RestClient` y Micrometer; el gateway reintenta la saturación de Gemini con `@Retryable` |
| **Actuator** (`health`, `info`, `metrics`) | Ambos servicios | Healthchecks de Docker Compose |
| **springdoc-openapi** (Swagger UI) | backend | Documentar y probar la API |
| **Testing**: `@WebMvcTest`, `@DataJpaTest` + **Testcontainers**, `spring-security-test` | `src/test` | Adaptadores probados de verdad; los services, **sin Spring** (Lab 10) |
| **ArchUnit** (ya lo usaban) | `ArchitectureTest` | Verificar automáticamente las reglas del hexágono y de los módulos |

---

## Convenciones (las del Lab 10)

```
com.allinedu.<module>/
├── domain/
│   ├── model/        records de Java puro que validan sus reglas
│   ├── port/in/      *UseCase        (lo que ofrece el módulo)
│   └── port/out/     *RepositoryPort, *Port (lo que necesita)
├── application/      *Service        (implementa el UseCase, SIN anotaciones de Spring)
└── infrastructure/
    ├── adapter/in/rest/            *Controller + DTOs (*Request / *Response)
    ├── adapter/out/persistence/    *Entity + *JpaRepository + *PersistenceAdapter
    ├── adapter/out/<otro-modulo>/  adaptadores hacia OTRO módulo (llaman a su UseCase)
    └── config/<Module>BeanConfig   crea los services con `new`
```

**Reglas** (verificadas con ArchUnit):
1. `domain` y `application` no importan `org.springframework` ni `jakarta.persistence`.
2. Un módulo solo usa el `domain.port.in` (y los modelos que expone) de otro módulo, nunca su `infrastructure`.
3. Cada paso termina con `./gradlew test` en verde **y la pantalla de la web correspondiente funcionando igual que antes**.

---

## Mapa de lo existente a los módulos

| Módulo | Endpoints (sin cambios) | Viene de (repo actual) | Tablas principales |
|---|---|---|---|
| `identity` | `POST /api/v1/auth/login` | `AuthService`, `JwtService`, `User`, `Role`, `RoleScope` | `cuentas_usuario`, `personas`, `roles`, `asignaciones_rol` |
| `school` | `GET /sections/me` · `GET /sections/{id}/students` | `SectionService`, `Section`, `Student` | `secciones`, `estudiantes`, `matriculas`, `ubicaciones_matricula`, `asignaciones_docentes` |
| `attendance` | `POST/GET /sections/{id}/attendance` | `AttendanceService`, `Jornada`, `Attendance` | `jornadas_asistencia`, `registros_asistencia` |
| `planning` | `GET /units/{id}` · `GET /units/{id}/document` · `GET/PUT /sessions/{id}` · `POST /sessions/{id}/approval` | `PlanningService` | `experiencias_aprendizaje`, `sesiones_planificadas`, `actividades_sesion`, currículo |
| `scheduling` | `GET /sections/{id}/week` · `GET /sections/{id}/slots/{slot}` · `POST …/session` · `POST/DELETE …/achieved` · `POST /sections/{id}/reschedules/proposal` · `POST /sections/{id}/reschedules` | `SlotService`, `RescheduleService`, parte de `PlanningService` | horarios, `reacomodos`, resultado de clases |
| `drafting` (telar) | `POST /sessions/{id}/draft` · `PUT /sessions/{id}/knots/{knot}` · `POST/GET /units/{id}/drafts` · `GET/PUT /me/classroom` | `DraftService`, `GeminiSessionDraftGenerator` | `generaciones_sesion`, nudos, "Mi aula" |
| `closure` | `GET /sections/{id}/closure` · `PUT /sections/{id}/closure/marks` | `ClosureService` | cierre de bimestre |

---

## Pasos

Prioridad: **A** = imprescindible, **B** = demuestra un lab, **C** = opcional.
Cada paso termina con `./gradlew test` en verde y la pantalla de la web correspondiente probada contra Supabase.

### Paso 0 — Base del proyecto · A ✅
- [x] 0.1 Esqueleto, `shared/` con `ProblemDetail`, `AppConfig`, Swagger y Actuator.
- [x] 0.2 Dependencias: quitar H2, MySQL y Flyway; agregar PostgreSQL, oauth2-resource-server, Testcontainers y ArchUnit.
- [x] 0.3 Copiar del repo actual `supabase/` (migraciones, semillas y scripts) y `web/` (sin `node_modules` ni `dist`).
- [x] 0.4 Copiar `backend/.env` y crear `backend/.env.example`; `application.properties` apuntando a Supabase con `ddl-auto=validate`; perfiles `local` y `test`.
- [x] 0.5 Renombrar las excepciones compartidas a las del repo actual (`BusinessRuleException`, `NotFoundException`, `ForbiddenException`, `UnauthorizedException`, `GeneratorUnavailableException`) y ajustar `ManejadorErrores` al JSON de error que la web ya lee.
- [x] 0.6 Test base de Testcontainers que aplica `supabase/migrations/` y verifica que JPA valida el esquema.
- [x] 0.7 `ArchitectureTest` (ArchUnit): `domain`/`application` sin Spring ni JPA, y módulos que solo se tocan por `port.in`.
- [x] 0.8 Configurar el proxy de Vite hacia `:8080` y verificar que la web levanta.

### Paso 1 — `identity` (login JWT) · A · S06–S07 + S10 ✅
- [x] 1.1 Dominio: `User`, `Role`, `RoleScope`; puerto de entrada `LoginUseCase`.
- [x] 1.2 Puertos de salida: `UserRepositoryPort`, `PasswordHasherPort`, `TokenIssuerPort`.
- [x] 1.3 `LoginService` (Java puro) + tests sin Spring (portados de `AuthServiceImplTest`).
- [x] 1.4 Persistencia: entidades `cuentas_usuario`, `personas`, `roles`, `asignaciones_rol` + adaptador + `@DataJpaTest` con Testcontainers.
- [x] 1.5 Seguridad: `SecurityConfig` como resource server (`JwtEncoder` / `JwtDecoder`), CORS, `BCryptPasswordHasher`, `CurrentUser` a partir del JWT.
- [x] 1.6 `AuthController` con el mismo `LoginRequest` / `LoginResponse` + test `@WebMvcTest`.
- [x] 1.7 Verificar: login desde la web con un usuario de la semilla.

### Paso 2 — `school` (secciones y estudiantes) · A ✅
- [x] 2.1 Dominio `Section`, `Student`; `SectionUseCase` y `StudentUseCase`.
- [x] 2.2 Puerto público `SectionAccessUseCase` (¿la sección es del docente?), para que lo usen los demás módulos.
- [x] 2.3 Persistencia: secciones, estudiantes, matrículas, ubicaciones y asignaciones docentes.
- [x] 2.4 Controller `GET /sections/me` y `GET /sections/{id}/students` + tests.
- [x] 2.5 Verificar: el escritorio de la web lista las secciones.

### Paso 3 — `attendance` · A ✅
- [x] 3.1 Dominio `Jornada`, `Attendance`, `EstadoAsistencia`, `EstadoJornada`; `AttendanceUseCase`.
- [x] 3.2 Adaptador hacia `school` (acceso a la sección y estudiantes) por su `port.in`.
- [x] 3.3 Persistencia de jornadas y registros; `@Transactional` en la frontera.
- [x] 3.4 Controller `POST/GET /sections/{id}/attendance` + tests (portados de `AttendanceServiceImplTest`).
- [x] 3.5 Verificar: pase de lista y corrección desde la web. (2026-12-02: guardada desde la web contra Postgres local)
  - API verificada (2026-12-01): lectura idéntica al backend original en Supabase y escritura cruzada idéntica en Postgres local. La pantalla de la web necesita `/week` (Paso 5): se prueba ahí.

### Paso 4 — `planning` · A ✅
**4a — Unidad y documento (solo lectura)** ✅
- [x] 4a.1 Dominio `UnitDetail`, `UnitDocument`, `Curriculum`; `UnitUseCase` (acceso por las secciones que da `school`).
- [x] 4a.2 `UnitService` + tests (portados de `PlanningServiceImplTest`).
- [x] 4a.3 Persistencia con `JdbcClient` (SQL del original); currículo en `CurriculumCatalog` con `@Cacheable("curriculo")`.
- [x] 4a.4 `GET /units/{id}` y `GET /units/{id}/document` + tests.
- [x] 4a.5 Verificado (2026-12-01) contra el backend original en Supabase: unidades 1 y 3 idénticas (detalle y documento), 38 ids con el mismo 404. La pantalla de la web necesita `/week` (Paso 5).

**4b — Sesión: ver, editar y aprobar (Regla 0a)** ✅
- [x] 4b.1 Dominio `SessionDetail`, `SessionEdit` (con su validación); `SessionUseCase`.
- [x] 4b.2 `SessionService` + tests (portados de `PlanningServiceImplTest`).
- [x] 4b.3 Persistencia con `JdbcClient`; escritura atómica (`@Transactional`); lo que escribe el docente queda con origen `DOCENTE`.
- [x] 4b.4 `GET/PUT /sessions/{id}` y `POST /sessions/{id}/approval` + tests.
- [x] 4b.5 Verificado (2026-12-01): las 37 sesiones de las unidades 1 y 3 idénticas al original en Supabase; en Postgres local, editar y aprobar cruzado entre ambos backends da el mismo resultado (origen GENERADA/DOCENTE, orden, evidencia, aprobación). La pantalla de la web necesita `/week` (Paso 5).

### Paso 5 — `scheduling` · A ✅
**5a — Semana y pantalla de la clase (solo lectura)** ✅
- [x] 5a.1 Dominio: `ScheduleBlock`, `Slot`, `ClassOccurrence`, `ClassOutcome`, `NextSessions`, `CourseSession`, `CoursePlan`, `LearningUnit`.
- [x] 5a.2 `WeekService` y `SlotService` + `UnitCalendarUseCase` en planning (acceso por puertos, sin validar docente en planning).
- [x] 5a.3 Persistencia `JdbcClient` del horario, clases, slot y resultado; eventos no lectivos excluidos.
- [x] 5a.4 `GET /sections/{id}/week` y `GET /sections/{id}/slots/{slotId}` + tests.
- [x] 5a.5 Verificado (2026-12-02): 17 semanas y 221 pantallas de clase idénticas al original en Supabase; web recorrida (escritorio, asistencia, documento, unidad, clase, sesión) y edición de sesión guardada desde la web en local.

**5b — Preparar clase, logrado y reacomodo** ✅
- [x] 5b.1 Preparar clase (`POST .../session`) y validar/deshacer logrado (`POST/DELETE .../achieved`).
- [x] 5b.2 Reacomodos (`POST .../reschedules/proposal` y `POST .../reschedules`) con `@Transactional`.
- [x] 5b.3 Tests portados (dominio, servicios, adaptadores, integración y atomicidad).
- [x] 5b.4 Verificado (2026-12-02) en Postgres local: preparar (asignar y crear), logrado/deshacer y reacomodo (proponer, aplicar, descartar) cruzados con el backend original dan semanas idénticas; en la web, "No se logró · aplazar" → propuesta → aplicar mueve la sesión y la semana la marca como aplazada. Corrección: `RescheduleService` deja de ser bean (solo existe el decorador transaccional).

### Paso 6 — `closure` · A ✅
- [x] 6.1 Dominio `BimesterClosure`, `AchievementLevel`; `ClosureUseCase` + tests.
- [x] 6.2 Persistencia y controller `GET /closure` y `PUT /closure/marks`.
- [x] 6.3 Verificado (2026-12-02): GET /closure idéntico al original en Supabase (3 secciones con bimestre abierto); en Postgres local, notas cruzadas entre ambos backends idénticas (A, AD, B/C con conclusión, upsert, trim) y mismos errores; web: registro auxiliar del III bimestre carga y guarda un B con conclusión. Mejora: la secretaria recibe 403 (antes 404) por @PreAuthorize.

### Paso 7 — `llm-gateway` + `drafting` (el telar) · B · S12 + S15 ✅
- [x] 7.1 Proyecto `llm-gateway/` (:8081): `POST /v1/generate` neutro → Gemini, con cadena de modelos de respaldo, `@Retryable`, timeouts, 502 → 503 y Actuator.
  - Verificado (2026-12-02): 15 tests; generación real con Gemini (1,5 s, JSON según el esquema); 400/502 reales; la API key no aparece en logs, errores ni Actuator.
- [x] 7.2 Core, `drafting`, dominio: `GeneratedDraft`, `Knot`, `DraftReview`, `WovenDraft`, `DraftContext` y las reglas fijas de nudos con su segundo intento.
- [x] 7.3 `SessionDraftGeneratorPort` con adaptador HTTP declarativo (`@HttpExchange`) hacia el gateway + test contra un `HttpServer` local.
- [x] 7.4 Preparación de la unidad en lote: `@Async` en infraestructura y estado consultable; el service queda sin `TaskExecutor`.
- [x] 7.5 "Mi aula" (`/me/classroom`), sin datos de estudiantes.
- [x] 7.6 Controllers del telar + tests (portados de `DraftServiceImplTest`).
- [x] 7.7 Verificar: generar, revisar nudos y preparar la unidad desde la web; con el gateway apagado aparece el aviso.
  - Verificado (2026-12-02) con Gemini real en Postgres local: borrador de una sesión en 5,6 s (8 actividades GENERADA, sin aprobar); preparación en lote de 9 sesiones en 33 s, una a una, 0 fallos; nudo «Cámbialo» recordado en Mi aula; rehacer con indicaciones; con el gateway apagado, 503 amable en 0,04 s y el resto sigue funcionando; la web ya no tiene ningún 404. Corrección: un 400 del gateway ya no se muestra como "no configurada".

### Paso 8 — Docker Compose · B · S12 ✅
- [x] 8.1 Dockerfile multietapa para `backend` y `llm-gateway` (Gradle + JDK 25 → JRE 25).
- [x] 8.2 Dockerfile de `web` (Node → Nginx con proxy `/api`).
- [x] 8.3 `docker-compose.yml` (backend, llm-gateway, web) con healthchecks de Actuator y `.env.example`.
- [x] 8.4 Verificar: `docker compose up --build` y la web funcionando en `localhost`.
  - Verificado (2026-12-02): `down -v` + `up` desde cero con los 4 servicios healthy; seeds completas (315 cuentas, docente modelo con 41 sesiones aprobadas); por Nginx en localhost:8000: SPA, login, telar con Gemini real (5 s); con `docker compose stop llm-gateway` la generación da 503 amable y el resto sigue. Correcciones: healthcheck de Postgres por TCP (antes podía quedar healthy durante initdb) y GEMINI_MODELS vacío ya no deja al gateway "no configurado".

### Paso 9 — Nuevos roles · por definir (al final)
- [ ] 9.1 Definir con el equipo: director, apoderado, alumno y suscripciones por rol.
- [ ] 9.2 Propuesta: dashboard del director como microservicio MVC sin BD (`reportes`, S13); canal con familias sobre las tablas que ya existen.

### Paso 10 — Consola Go · C · S11/S13
- [ ] 10.1 Pase de lista rápido desde la terminal contra la misma API.

### Paso 11 — Documentación para la presentación · A
- [ ] 11.1 `README.md`: antes y después, cómo ejecutar, tabla "lab → dónde está" y tabla "Spring → dónde está".
- [ ] 11.2 Guion de demo: login → semana → pase de lista → preparar la unidad → apagar el gateway (503) → reacomodo.

---

## Fuera de alcance (a propósito)
Ficha diferenciada, evidencia por criterio y banco de ítems (siguen siendo roadmap del producto), pagos reales,
Spring Modulith, Kafka o RabbitMQ, separar el core en microservicios.
