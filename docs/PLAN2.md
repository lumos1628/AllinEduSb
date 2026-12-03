# Plan 2 — Cierre de AllinEdu docente para la presentación (jueves 3 de diciembre)

Reemplaza los pasos 9–11 de `docs/PLAN.md` (los pasos 0–8 siguen como están). Sale de la auditoría del
2 de diciembre. **Solo entra lo que está aquí**: cualquier idea nueva va al roadmap del README.

**Estado: pendiente de aprobación de Gabriel.**

## Cómo trabajamos (igual que en los pasos 0–8)

```
Plan (este archivo) ──► Claude lee el código y escribe el prompt preciso de UN paso
                    ──► DeepSeek lo implementa ──► Claude verifica (tests, código, pantalla)
                    ──► corrección si hace falta ──► siguiente paso
```

Excepciones, porque no las puede hacer DeepSeek:
- **Paso 14 (limpieza del VPS):** `sudo` pide contraseña y nadie más que Gabriel la escribe. Los scripts ya están
  escritos para que Gabriel los lea y los ejecute.
- **Paso 15 (despliegue):** lo ejecuta Claude por SSH con la llave, sin `sudo`.

## Arquitectura final

**Monolito modular hexagonal** con servicios satélite para la IA.

```
 🖥️ Web     📱 APK
     └──┬──┘
   HTTPS · Caddy  ← lo único abierto a internet (VPS)
        ▼
 CORE · monolito modular hexagonal (Spring Boot)
 identity · school · attendance · planning · scheduling · closure · drafting · assistant (nuevo)
   │               │ telar                     │ chat
   ▼               ▼                           ▼
 PostgreSQL   llm-gateway (Spring) ◄────── mascota (Go)
              capa anticorrupción          conversación de Titus
                   ▼
                Gemini
```

## Horario y cortes

| Hora | Hito | Si no llega |
|---|---|---|
| 21:30 | VPS limpio y con la versión actual (sin mascota) en HTTPS | Se presenta desde la laptop con Docker Compose |
| 23:30 | Mascota funcionando en local (pasos 10–13) | Se presenta sin mascota y se muestra como diseño |
| 00:30 | Mascota en el VPS, APK instalada, documentos listos | — |
| 01:00 | Commits y `git push` | **Obligatorio**: no se termina la noche sin respaldo en GitHub |

## Checklist

| Paso | Qué | Quién | Estado |
|---|---|---|---|
| 9 | Correcciones de la auditoría | Claude | ✅ hecho, por aprobar |
| 10 | `llm-gateway`: historial y texto libre | DeepSeek → Claude verifica | ✅ |
| 11 | `mascota/` en Go | DeepSeek → Claude verifica | ✅ |
| 12 | Módulo `assistant` en el core | DeepSeek → Claude verifica | ✅ |
| 13 | Titus en la web | DeepSeek → Claude verifica | ✅ |
| 14 | Respaldo y limpieza del VPS | Gabriel (scripts listos) | ✅ |
| 15 | Despliegue en el VPS | Claude | ✅ |
| 16 | APK del docente apuntando al VPS | DeepSeek → Claude verifica | ✅ 16a · ⏳ 16b |
| 17 | `DEMO.md`, `ARQUITECTURA.md` y README | DeepSeek → Claude verifica | ⏳ |
| 18 | Commits por paso y `git push` | Claude, con el ok de Gabriel | ⏳ |

Fuera de hoy, a propósito: Spring Modulith, reescribir la APK con Room/Hilt/WorkManager, familia y dirección.

---

## Paso 9 — Correcciones de la auditoría ✅ (hecho por Claude, por aprobar)

- [x] `docker-compose.yml`: postgres, backend y gateway publicados solo en `127.0.0.1`; la web sigue abierta
  para probar desde el celular.
- [x] `application.properties`: sin valor por defecto para `JWT_SECRET` (el repo es público). Sin clave, el
  backend no arranca. Los 221 tests siguen en verde.
- [x] Servicio `mascota` en Compose (perfil `mascota`, privado), `MASCOTA_URL` en el backend y propiedades
  `allinedu.mascota.*`.
- [x] Producción y VPS: `deploy/docker-compose.prod.yml`, `deploy/Caddyfile`, `deploy/desplegar.sh` y
  `deploy/vps/01-respaldo.sh`, `02-limpieza.sh` y `03-preparar.sh`.
- [ ] `docs/PLAN.md`: corregir las frases que no coinciden con el código (eventos de Spring, `.env`, móvil).
  Va en el Paso 17.

---

## Pasos 10–13 — La mascota (DeepSeek)

### Reglas para DeepSeek

1. Haz **solo** el paso que se te pide. No toques archivos de otros pasos.
2. **No hagas commits.** Claude revisa y los hace al final.
3. Convenciones del Lab 10 (`docs/PLAN.md`, sección «Convenciones»): `domain` y `application` sin Spring,
   adaptadores en `infrastructure`, services creados con `new` en `*BeanConfig`. `ArchitectureTest` debe pasar.
4. **Nunca** viajan datos de estudiantes (nombres, notas, asistencia) hacia la mascota ni hacia el gateway.
5. No cambies el contrato de ninguna ruta `/api/v1` que ya existe: solo se agregan rutas nuevas.
6. Comentarios en español, breves, con el mismo estilo del código que ya existe.
7. Al terminar: corre los tests del proyecto que tocaste, marca tus casillas aquí y resume qué hiciste y qué no
   pudiste hacer.

### El viaje de un mensaje

```
web (Mascota.tsx) ──POST /api/v1/assistant/messages──► core: módulo assistant
                                                          │ arma el contexto permitido (pantalla + nombre)
                                                          ▼ POST http://mascota:8082/v1/chat   (red privada)
                                                       mascota (Go): personalidad + últimos 20 mensajes
                                                          ▼ POST http://llm-gateway:8081/v1/generate
                                                       llm-gateway (Spring) ──► Gemini
```

La mascota y el gateway **no se publican a internet**: solo el core los llama. Por eso no validan tokens.

### La mascota

El nombre es configuración (`MASCOTA_NOMBRE`) y una constante en la web: cambiarlo no toca la lógica.
**Nombre: Titus** (se pronuncia «Táitus»): un puma de los Andes, guardián del docente. El diseño es **original**:
no copia personajes, armaduras ni símbolos de otras marcas.

Diseño para el SVG del Paso 13:
- **Cuerpo:** puma andino joven y fuerte, de busto (cabeza y hombros). Pelaje ocre dorado (#c8913f), hocico y
  pecho crema (#f1e2c4), punta de las orejas y marcas del hocico marrón oscuro (#4a3424).
- **Rostro:** ojos ámbar con mirada firme, cejas marcadas y una sonrisa contenida. Seguro, no infantil.
- **Ropa:** poncho corto o una banda en el pecho con un tocapu sencillo, en los colores de la app (usa las
  variables CSS de `App.css`).
- **Silueta:** debe reconocerse a 48 px: orejas redondeadas y un hocico ancho.

**Estados**, como clases CSS sobre el mismo SVG:

| Estado | Cuándo | Animación |
|---|---|---|
| `idle` | por defecto | respira (escala 1 → 1.02) |
| `saluda` | al abrir el chat | levanta una pata y mueve las orejas |
| `piensa` | esperando respuesta | inclina la cabeza; tres puntos |
| `celebra` | la respuesta llegó | salto corto |
| `descansa` | el servicio respondió 503 | ojos cerrados y «z» |

Con `prefers-reduced-motion: reduce` no hay animaciones.

### Contratos

**Core (público, con JWT, rol DOCENTE)**

```
POST /api/v1/assistant/messages      {"message": "…", "screen": "home"}
  200 {"reply": "…"}
  400 si message está vacío o pasa de 1000 caracteres, o screen no es válida
  503 {"error": 503, "message": "Titus está descansando. Intenta en un momento."}  (ProblemDetail, como los demás errores)
DELETE /api/v1/assistant/conversation → 204
```

Valores de `screen`: los mismos `kind` de `View` en `web/src/App.tsx`: `home`, `attendance`, `unit`,
`session`, `slot`, `class`, `instrument` y `closure`.

**mascota (privado, puerto 8082)**

```
POST /v1/chat   {"conversationId": "docente-42", "teacherName": "Rosa", "screen": "…descripción…", "message": "…"}
  200 {"reply": "…"}
  400 {"error": "…"} datos inválidos
  503 {"error": "…"} el gateway falló o no responde
DELETE /v1/chat/{conversationId} → 204
GET /health → 200 {"status":"UP"}
```

**llm-gateway (privado, puerto 8081): se agrega `history`, que es opcional**

```
POST /v1/generate {"system": "…", "prompt": "…", "temperature": 0.7,
                   "responseSchema": null,
                   "history": [{"role": "user", "text": "…"}, {"role": "assistant", "text": "…"}]}
```


### Paso 10 — `llm-gateway`: conversación y texto libre

- [x] `GenerateRequest` y `LlmRequest` aceptan `history`, una lista opcional de turnos `{role, text}`.
  - `role` puede ser `user` o `assistant`.
  - Máximo 40 turnos y `text` no vacío; si no se cumple, se responde 400 con el formato de error actual.
- [x] `GeminiProvider` arma `contents` así:
  - primero los turnos del historial (`user` → `"user"`, `assistant` → `"model"`);
  - al final el `prompt` como turno `"user"`.
- [x] `responseMimeType: application/json` **solo** se envía cuando hay `responseSchema`. Sin esquema, Gemini
  responde texto. El telar siempre manda esquema, así que no cambia.
- [x] Tests:
  - el historial se traduce en orden y con los roles de Gemini;
  - sin esquema no hay `responseMimeType`;
  - con esquema sigue igual;
  - 400 con un rol inválido.
- [x] `./gradlew test` en `llm-gateway` en verde.

### Paso 11 — `mascota/`: microservicio en Go (Labs 13 y 15)

Es el `chatbot-service` de la semana 15, escrito en Go como el microservicio del Lab 13.

- [x] Carpeta `mascota/` en la raíz con `go.mod` (`module allinedu/mascota`, Go 1.26).
  - **Solo biblioteca estándar:** `net/http`, `encoding/json`, `sync`, `log/slog`.
- [x] Estructura simple:
  - `main.go`: configuración y servidor;
  - `chat.go`: el handler y las reglas;
  - `store.go`: el historial en memoria;
  - `gateway.go`: el cliente del llm-gateway;
  - `persona.go`: la personalidad;
  - con sus `*_test.go`.
- [x] Configuración por variables de entorno:
  - `PORT`, por defecto `8082`;
  - `GATEWAY_URL`, por defecto `http://localhost:8081`;
  - `MASCOTA_NOMBRE`, por defecto `Titus`.
- [x] `ConversationStore` (un mapa con `sync.Mutex`):
  - guarda los turnos por `conversationId` y conserva **los últimos 20 mensajes**;
  - **solo guarda el turno si el gateway respondió bien**, como en la semana 15.
- [x] Llamada al gateway (`POST {GATEWAY_URL}/v1/generate`):
  - `system` = personalidad + contexto;
  - `prompt` = el mensaje;
  - `history` = el historial guardado;
  - `temperature` = 0.7;
  - sin `responseSchema`;
  - timeout de 60 s.
- [x] Errores:
  - si el gateway falla, no responde o devuelve un estado distinto de 2xx, la mascota responde 503 `{"error": …}`;
  - si la petición es inválida (`message` vacío o de más de 1000 caracteres, o falta `conversationId`), 400.
- [x] Personalidad, en `persona.go` y tal cual (reemplaza `%s` por el nombre):

  > Eres %s, un puma de los Andes y compañero de los docentes de primaria del Perú en AllinEdu.
  > Hablas en español peruano claro, cálido y directo. Respondes corto: máximo cuatro oraciones o cinco viñetas.
  > Conoces el Currículo Nacional de la Educación Básica, la planificación por unidades y sesiones, la evaluación
  > formativa y la RVM 048-2024. Sobre AllinEdu: el escritorio muestra la semana del docente; desde una clase se
  > marca si se logró y, si no, AllinEdu propone un reacomodo que el docente revisa y aplica; el telar genera
  > borradores de sesiones que el docente revisa y aprueba; «Mi aula» guarda cómo es su aula.
  > Reglas: aconsejas, no actúas: nunca digas que hiciste un cambio, explica dónde hacerlo. La IA propone y el
  > docente decide. Nunca pidas ni repitas nombres ni datos personales de estudiantes; si el docente los
  > escribe, no los repitas y recuérdale con amabilidad que no hace falta. Si no sabes algo, dilo. No inventes
  > normas, fechas ni datos oficiales.

  y agrega al final: `Docente: <teacherName>. Pantalla actual: <screen>.`
- [x] `Dockerfile` multietapa:
  - compila con `golang:1.26-alpine` y `CGO_ENABLED=0`;
  - imagen final `alpine:3.22` con usuario sin privilegios y el binario solo;
  - `EXPOSE 8082`;
  - `HEALTHCHECK` con `wget` a `/health`.
- [x] Tests con `httptest`, usando un gateway falso:
  - respuesta correcta;
  - recorte a 20 mensajes;
  - con el gateway caído, 503 y el turno **no** se guarda;
  - 400 con un mensaje vacío;
  - el `system` lleva el nombre y la pantalla.
- [x] `go vet ./... && go test ./...` en verde y `docker build -t allinedu-mascota mascota/` funciona.
- [x] **No** edites `docker-compose.yml`: el servicio ya está en el compose (Paso 9).

### Paso 12 — Módulo `assistant` en el core

Un hexágono pequeño, como los demás módulos.

- [x] `domain/model/AssistantScreen`: un enum con los 8 valores de `screen` y una descripción en español para
  cada uno. Por ejemplo, `home` → «el escritorio con la semana del docente». Así el servidor decide qué
  contexto existe y el cliente no puede mandar texto libre.
- [x] `domain/model/AssistantReply` (un record con `reply`).
- [x] `domain/port/in/AssistantUseCase`, con dos operaciones:
  - `reply(Long teacherId, String teacherName, String screen, String message)`;
  - `reset(Long teacherId)`.
- [x] `domain/port/out/MascotaPort`, con `chat(conversationId, teacherFirstName, screenDescription, message)` y
  `forget(conversationId)`.
- [x] `application/AssistantService` (Java puro):
  - valida el mensaje (no vacío, máximo 1000 caracteres) y la pantalla (que exista en el enum);
  - el `conversationId` es `"docente-" + teacherId`;
  - envía **solo el primer nombre** del docente.
- [x] `infrastructure/adapter/out/mascota`: interfaz `@HttpExchange` y adaptador. Sigue el patrón de
  `drafting/…/llm/LlmGatewayClient` y `DraftingBeanConfig`:
  - `@ImportHttpServices(group = "mascota")` con su propio group configurer;
  - propiedades `allinedu.mascota.url`, `connect-timeout` y `read-timeout`, en un record
    `@ConfigurationProperties` validado. **Ya están en `application.properties`** (se agregaron en el Paso 9): no
    las dupliques.
  - Si la mascota no responde o devuelve un error, lanza una excepción que el `GlobalExceptionHandler` convierte
    en el 503 del contrato, con los campos compatibles `error` y `message`.
- [x] `infrastructure/adapter/in/rest/AssistantController`:
  - `POST /api/v1/assistant/messages` y `DELETE /api/v1/assistant/conversation`;
  - `@PreAuthorize("hasRole('DOCENTE')")` y `@AuthenticationPrincipal AuthenticatedUser`;
  - DTOs `AssistantMessageRequest` (`@Valid`) y `AssistantMessageResponse`.
- [x] `infrastructure/config/AssistantBeanConfig` crea el service con `new`.
- [x] Tests:
  - `AssistantServiceTest` sin Spring: validaciones; solo el primer nombre; el conversationId; **el mensaje
    hacia la mascota no lleva nada más que pantalla, primer nombre y mensaje**;
  - `@WebMvcTest` del controller: 200, 400, 401 sin token, 403 con otro rol y 503;
  - test del adaptador con `MockRestServiceServer`, o con el mismo enfoque de `LlmGatewayDraftGeneratorTest`.
- [x] `./gradlew test` completo en verde, `ArchitectureTest` incluido.

### Paso 13 — La mascota en la web

- [x] `web/src/services/api.ts`: agrega `assistantMessage(message, screen)` y `assistantReset()`. Usa el
  mismo `authSend`.
  - Si la respuesta es 503, debe permitir distinguirla para mostrar el estado `descansa`.
- [x] `web/src/components/Mascota.tsx`, más sus estilos en `App.css`:
  - **Botón flotante** abajo a la derecha, con el SVG de la mascota (ver «La mascota»). Debe verse bien a 360 px
    de ancho.
  - **Burbuja de consejo local, sin IA:** al cambiar de pantalla muestra un consejo corto según `view.kind`,
    durante 6 s. Uno o dos consejos por pantalla, que hablen de cómo usar esa pantalla. Por ejemplo, en `class`:
    «Si la clase no se logró, márcalo: te propongo cómo reacomodar las siguientes».
  - **Panel de chat** al tocar el botón:
    - lista de mensajes, campo de texto con contador hasta 1000 y botón Enviar;
    - botón «Nueva conversación», que llama a `assistantReset`;
    - `aria-live="polite"` en las respuestas;
    - se cierra con Escape.
  - Estados del SVG: `saluda` al abrir, `piensa` mientras espera, `celebra` al llegar la respuesta y `descansa`
    con un 503. En `descansa` dice: «Estoy descansando un momento. Lo demás de AllinEdu sigue funcionando».
  - Una constante `MASCOTA = { nombre: 'Titus' }` en un solo lugar.
- [x] Monta `<Mascota view={view} />` en `App.tsx` solo cuando hay sesión iniciada.
- [x] En la pantalla de «Mi aula» (busca `classroom` en `api.ts` y en los componentes), agrega bajo el campo de
  texto: «No escribas nombres de estudiantes: este texto se usa para generar borradores con IA».
- [x] `npm --prefix web run build` sin errores de TypeScript.

---

## Paso 14 — Respaldo y limpieza del VPS (Gabriel)

**VPS:** `149.34.50.144` (Debian 12, 2 vCPU, 1,9 GB de RAM, 40 GB de disco).
**Dominio:** `https://allinedu.149.34.50.144.nip.io`. nip.io convierte el nombre en la IP y Caddy saca el
certificado HTTPS solo. Con dominio propio, basta con cambiar `DOMINIO` en `/opt/allinedu/.env`.

### Qué había y qué pasa con cada cosa

| Encontrado (2-dic) | Qué era | Acción |
|---|---|---|
| `allinedu-backend.service` (Java en el 8080) | El backend anterior de AllinEdu | Se borra; lo reemplaza el compose |
| `dulce-aroma.service` (gunicorn en el 8001), `/opt/dulce_aroma`, usuario `dulce` | Otro proyecto | Respaldo y se borra |
| `nodered`, `nodered-daniela`, `mosquitto`, `mosquitto-daniela`, usuarios `daniela` y `nicole` | Proyectos de IoT | Respaldo y se borra |
| `cloudflared` + `manage.py runserver` (lanzados a mano) | Un túnel temporal | Se detiene y se borra |
| Nginx + certbot | Proxy de lo anterior | Se borra; lo reemplaza Caddy dentro de Docker |
| `PasswordAuthentication yes` y `PermitRootLogin yes` en `sshd_config.d/00-cloud-init.conf` | **Riesgo:** se podía entrar como root con contraseña | Solo con llave y sin root |
| Sin swap y sin Docker | — | 2 GB de swap y Docker Engine |

### Cómo queda

```
Internet ──► :443 Caddy (HTTPS) ──► web (Nginx: SPA + /api) ──► backend (core)
             :80  (redirige a 443)                                  ├──► postgres
                                                                    ├──► llm-gateway ──► Gemini
                                                                    └──► mascota (Go) ──► llm-gateway
ufw: solo 22, 80 y 443. Solo Caddy publica puertos; lo demás vive en la red privada de Docker.
```

Cada contenedor tiene un límite de memoria (`deploy/docker-compose.prod.yml`), y las JVM calculan su heap sobre
ese límite. Las imágenes se construyen en la laptop y se suben ya hechas: con 2 GB, Gradle no alcanza en el VPS.

### Comandos (desde la laptop, en la raíz del repo)


Todos se ejecutan **desde la laptop, en la raíz del repo**.

#### 0. Copiar los scripts al VPS

```bash
ssh gabriel@149.34.50.144 'mkdir -p /var/tmp/allinedu-vps' && scp deploy/vps/*.sh gabriel@149.34.50.144:/var/tmp/allinedu-vps/
```

#### 1. Respaldo de todo

```bash
ssh -t gabriel@149.34.50.144 sudo bash /var/tmp/allinedu-vps/01-respaldo.sh
```

```bash
mkdir -p ~/Escritorio/respaldo-vps && scp 'gabriel@149.34.50.144:/var/tmp/respaldo-vps-*.tar.gz' ~/Escritorio/respaldo-vps/
```

Comprobar que el respaldo se abre:

```bash
tar -tzf ~/Escritorio/respaldo-vps/respaldo-vps-*.tar.gz | head
```

#### 2. Limpieza

Pide escribir `SI`.

```bash
ssh -t gabriel@149.34.50.144 sudo bash /var/tmp/allinedu-vps/02-limpieza.sh
```

#### 3. Preparar: swap, Docker, firewall, SSH y respaldo diario

```bash
ssh -t gabriel@149.34.50.144 sudo bash /var/tmp/allinedu-vps/03-preparar.sh
```

**Antes de cerrar esa sesión**, en otra terminal comprobar que se sigue entrando con la llave y que
`docker` funciona sin `sudo`:

```bash
ssh gabriel@149.34.50.144 'docker ps && free -h && sudo -n ufw status 2>/dev/null; echo ok'
```

---

## Paso 15 — Despliegue (Claude, por SSH con la llave)

#### 4. Primer despliegue (sin la mascota)

```bash
deploy/desplegar.sh backend llm-gateway web
```

- Imprime **la contraseña de las cuentas demo del VPS**. Es distinta de `demo123` porque el repo es público:
  guárdala para la demo.
- La primera vez, Postgres tarda unos minutos en migrar y sembrar. Se puede seguir así:

```bash
ssh gabriel@149.34.50.144 'cd /opt/allinedu && docker compose logs -f postgres backend'
```

#### 5. Verificar

- `https://allinedu.149.34.50.144.nip.io` desde la laptop **y desde el celular con datos móviles**, sin wifi.
- Iniciar sesión con `tutor.5a@allinedu.test` y la contraseña del paso 4.
- Probar la semana, una clase y el telar.

#### 6. Cuando la mascota esté lista (pasos 10–13)

```bash
deploy/desplegar.sh backend llm-gateway web mascota
```

#### 7. Mañana antes de la demo: reiniciar solo la base

La docente modelo marca como logradas las clases **anteriores al día en que se crea la base**. Este comando
borra solo el volumen de Postgres y conserva los certificados de Caddy:

```bash
ssh gabriel@149.34.50.144 'cd /opt/allinedu && docker compose stop backend postgres && docker compose rm -f postgres && docker volume rm allinedu_postgres_data && docker compose up -d'
```

#### Si algo falla

| Síntoma | Qué mirar |
|---|---|
| La página no carga | `docker compose ps` y `docker compose logs caddy` (¿obtuvo el certificado?) |
| 502 en la web | El backend sigue arrancando o está sin memoria: `docker compose logs backend` y `docker stats --no-stream` |
| El telar dice "no disponible" | `docker compose logs llm-gateway`: ¿está `GEMINI_KEY` en `.env`? |
| No entra por SSH después del paso 3 | Entrar por la consola web del proveedor y revisar `/etc/ssh/sshd_config.d/00-cloud-init.conf` |

---

## Paso 16 — APK del docente, híbrida (DeepSeek → Claude verifica)

La APK original solo trae login, secciones y pase de lista. Pasar las ~20 pantallas de la web a Kotlin no
entra hoy. La solución es una **app híbrida**, un patrón común en apps reales:

- **Nativo (Compose):** lo que el docente hace de pie en el aula, el pase de lista. Rápido y sin depender de la web.
- **WebView:** todo lo demás (semana, unidades, sesiones, telar, cierre y Titus). Reutiliza la web desplegada,
  así que no se duplican pantallas ni reglas.
- **Una sola sesión:** la app le pasa su token a la web. El docente inicia sesión una vez.
- Se envía por WhatsApp, así que es un **APK debug**, firmado con la llave de depuración. No se usa adb ni el emulador
  (la laptop se pone lenta).

### 16a — Traer la app y apuntarla al VPS ✅

- [x] Copiar `mobile/` de `~/Escritorio/Repos/AllinEdu/mobile` a este repo, sin `local.properties` ni `build/`
  (en el `.gitignore`).
- [x] `http://` solo en debug local: `usesCleartextTraffic` salió del manifest principal y quedó en
  `app/src/debug/AndroidManifest.xml`.
- [x] Compilar con Java 21 y `-Pallinedu.debugApiBaseUrl=https://allinedu.149.34.50.144.nip.io`; el APK quedó en
  `~/Escritorio/AllinEdu-docente.apk`.

### 16b — La web completa dentro de la app ⏳

- [x] Lee primero `presentation/MainActivity.kt`, `presentation/HomeScreen.kt`, `data/TokenStore.kt`,
  `data/ApiAllinEduRepository.kt` y `AllinEduApp.kt`. La web guarda la sesión en `localStorage`, con las claves
  `allinedu_token` y `allinedu_name` (`web/src/services/api.ts`).
- [x] `presentation/WebAppScreen.kt` (nuevo): `@Composable WebAppScreen(baseUrl, token, userName, onBack)` con
  `AndroidView { WebView }`.
  - `javaScriptEnabled` y `domStorageEnabled`. **Sin** `addJavascriptInterface`, sin acceso a archivos y sin
    contenido mixto.
  - `shouldOverrideUrlLoading`: si el host es distinto del de `baseUrl`, se abre en el navegador del sistema.
  - `onPageFinished`, **solo la primera vez** (con una bandera):
    `localStorage.setItem('allinedu_token', …)`, `localStorage.setItem('allinedu_name', …)` y `location.reload()`.
    Los literales se arman con `org.json.JSONObject.quote(...)`. El token **nunca** va al log.
  - Atrás (`BackHandler`): `goBack()` si se puede; si no, `onBack()`.
  - Mientras carga la primera vez, un `LinearProgressIndicator`.
  - Sin conexión (`onReceivedError` del frame principal): el texto «No hay conexión. La planificación necesita
    internet; el pase de lista no.» y un botón Reintentar.
- [x] Leer el token guardado desde el repositorio, o exponer `TokenStore` desde `AllinEduApp`. Sin duplicar el
  almacenamiento.
- [x] `MainActivity`: con `selectedModule == "planning"` se muestra
  `WebAppScreen(BuildConfig.API_BASE_URL, token, userName, onBack = { selectedModule = null })`. Si no hay
  token, vuelve al login.
- [x] `HomeScreen`: la tarjeta de planning deja de decir «Próximamente». Título «Planificación» y descripción
  «Tu semana, unidades, sesiones, el telar y Titus». Las demás tarjetas no cambian.
- [x] Compilar igual que en 16a y reemplazar `~/Escritorio/AllinEdu-docente.apk`.
- [ ] Gabriel lo instala desde WhatsApp y prueba con datos móviles:
  1. Login.
  2. Pase de lista nativo.
  3. Planificación sin volver a iniciar sesión.
  4. Hablar con Titus.
  5. Atrás regresa al inicio.
  6. El pase de lista se ve en la web.
- [x] Roadmap (no hoy): reescritura nativa con la arquitectura de Google (Room, WorkManager, Hilt, animaciones) y
  pase de lista sin señal.

## Paso 17 — Documentos para la presentación (DeepSeek → Claude verifica)

- [x] `docs/DEMO.md`: preparación (reiniciar la base, cuentas y contraseña del VPS), guion de 5 minutos con qué
  decir en cada pantalla, plan B (Gemini caído, sin internet) y preguntas probables del jurado con sus respuestas.
- [x] `docs/ARQUITECTURA.md`, para aprender y defender:
  - el nombre (monolito modular hexagonal + satélites; patrón «ciudadela»);
  - el diagrama;
  - el recorrido de un pase de lista por las capas;
  - por qué no microservicios por módulo ni por rol;
  - las decisiones y deudas de la auditoría (lecturas cruzadas por SQL, un rol por token);
  - Spring Modulith como siguiente paso.
- [x] `README.md`: qué es, cómo se ejecuta (local, Docker y VPS), tabla «Lab → dónde está», tabla
  «Spring → dónde está» y roadmap (familia, dirección, APK offline).
- [x] `docs/PLAN.md`: corregir lo que no coincide con el código (eventos de Spring, `.env`, móvil).

## Paso 18 — Commits y push (Claude, con el ok de Gabriel)

- [ ] Un commit por paso (8, 9, 10–13, 15, 16, 17).
- [ ] `git push -u origin feature/arquitectura`. El repo es público; ya se revisó que no haya secretos.
