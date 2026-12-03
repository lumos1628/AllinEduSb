# AllinEdu

AllinEdu es una aplicación de gestión pedagógica para docentes de primaria del Perú. Reúne la semana del
docente, el pase de lista, la planificación por unidades y sesiones, el cierre de bimestre y una mascota
llamada Titus que aconseja sin reemplazar la decisión del docente.

La arquitectura es un **monolito modular hexagonal con servicios satélite**: un core Spring Boot con ocho
módulos, un `llm-gateway` que aísla a Gemini y una mascota en Go. La explicación completa está en
[ARQUITECTURA](docs/ARQUITECTURA.md).

## Estructura del repositorio

| Carpeta | Qué contiene |
|---|---|
| `backend/` | Core Spring Boot (monolito modular hexagonal): reglas, API `/api/v1`, persistencia y seguridad. |
| `llm-gateway/` | Microservicio Spring que traduce pedidos neutros a Gemini (capa anticorrupción, S15). |
| `mascota/` | Microservicio Go de Titus: personalidad, historial en memoria y llamada al gateway. |
| `web/` | SPA en React + Vite que usa el contrato `/api/v1`. |
| `mobile/` | App Android Kotlin + Compose, híbrida: pase de lista nativo y el resto en WebView. |
| `supabase/` | Migraciones y semillas de PostgreSQL; es la fuente de verdad del esquema. |
| `deploy/` | Compose de producción, Caddy y scripts de despliegue y limpieza del VPS. |
| `docs/` | Demo, arquitectura, planes y guía de Docker. |

## Cómo ejecutarlo

### Docker local

```bash
cp .env.example .env
# Completa JWT_SECRET (openssl rand -hex 32). GEMINI_KEY es opcional.
docker compose --profile mascota up --build
```

Abrir `http://localhost:8000`. La contraseña local de demo es `demo123`; la cuenta principal es
`tutor.5a@allinedu.test`. El detalle de servicios, puertos y reinicio de la base está en
[docs/DOCKER.md](docs/DOCKER.md).

### Desarrollo

`.claude/launch.json` trae las configuraciones para levantar `web`, `backend`, `backend-local` y
`llm-gateway` por separado. Para usar PostgreSQL local:

```bash
./supabase/aplicar_local.sh
SPRING_PROFILES_ACTIVE=local ./backend/gradlew -p backend bootRun
```

La web se levanta con `npm --prefix web run dev`; la mascota, con `cd mascota && go run .`. Las variables de
entorno y el flujo de Docker están en [docs/DOCKER.md](docs/DOCKER.md).

### VPS

El despliegue se hace desde la laptop con `deploy/desplegar.sh`; el VPS no compila porque tiene 2 GB de RAM.
Los pasos completos, el reinicio de la base y las verificaciones están en [PLAN2](docs/PLAN2.md), Pasos 14 y
15. La contraseña de demo del VPS está en `ALLINEDU_DEMO_PASSWORD` de `/opt/allinedu/.env`.

### APK del docente

```bash
cd mobile
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew assembleDebug \
  -Pallinedu.debugApiBaseUrl=https://allinedu.149.34.50.144.nip.io --console=plain
```

El APK queda en `mobile/app/build/outputs/apk/debug/app-debug.apk`. Es un build debug, firmado con la llave
de depuración, y usa HTTPS. El comando completo y la instalación están en [PLAN2](docs/PLAN2.md), Paso 16.

## Lab → dónde está

| Lab | Archivo o clase real | Qué demuestra |
|---|---|---|
| S06–S07 | `backend/src/main/java/com/allinedu/identity/infrastructure/security/SecurityConfig.java`, `AuthController.java`, `LoginRequest.java` | Spring Security con OAuth2 Resource Server, JWT propio y DTOs validados con `@Valid`. |
| S10 | `backend/src/test/java/com/allinedu/ArchitectureTest.java` y los ocho módulos de `backend/src/main/java/com/allinedu/` | Arquitectura hexagonal: dominio y aplicación puros; módulos que solo se hablan por sus puertos de entrada. |
| S11 | Controladores de `backend/src/main/java/com/allinedu/*/infrastructure/adapter/in/rest/`, `backend/src/main/resources/application-local.properties`, `mobile/app/src/main/java/com/allinedu/mobile/data/ApiAllinEduRepository.kt` | API REST; cambio de Supabase a PostgreSQL local solo por configuración; un segundo cliente (la APK) usa la misma API. |
| S12 | `docker-compose.yml`, `llm-gateway/Dockerfile`, `backend/Dockerfile`, `web/Dockerfile` | Servicios en contenedores separados, red privada y Docker Compose. |
| S13 | `mascota/main.go`, `mascota/chat.go`, `mascota/store.go`, `mascota/Dockerfile` | Microservicio en Go sin base de datos, con biblioteca estándar y contenedor multietapa. |
| S15 | `backend/src/main/java/com/allinedu/assistant/`, `mascota/`, `llm-gateway/src/main/java/com/allinedu/gateway/provider/GeminiProvider.java` | Chatbot con historial reenviado y `llm-gateway` como capa anticorrupción entre el core y Gemini. |

## Spring → dónde está

Solo se listan las funcionalidades que existen en el código actual.

| Funcionalidad | Archivo o clase real | Para qué |
|---|---|---|
| Spring Web MVC + Bean Validation (`@Valid`) | `backend/src/main/java/com/allinedu/attendance/infrastructure/adapter/in/rest/AttendanceController.java`, `backend/src/main/java/com/allinedu/assistant/infrastructure/adapter/in/rest/AssistantMessageRequest.java` | API REST y validación de los DTOs de entrada. |
| `@RestControllerAdvice` + `ProblemDetail` | `backend/src/main/java/com/allinedu/shared/infrastructure/web/GlobalExceptionHandler.java`; `llm-gateway/src/main/java/com/allinedu/gateway/api/GlobalExceptionHandler.java` | Errores uniformes con los campos `error` y `message`. |
| Spring Security + OAuth2 Resource Server + `@PreAuthorize` | `backend/src/main/java/com/allinedu/identity/infrastructure/security/SecurityConfig.java`, `AuthenticatedUserJwtConverter.java`; controllers de `assistant`, `closure` y `drafting` | Login JWT y acceso por rol. |
| CORS | `backend/src/main/java/com/allinedu/identity/infrastructure/security/SecurityConfig.java`, `CorsProperties.java` | Permitir la web de desarrollo y los orígenes configurados. |
| Spring Data JPA: consultas derivadas, `@Query` y `@EntityGraph` | `backend/src/main/java/com/allinedu/identity/infrastructure/adapter/out/persistence/repository/CuentaUsuarioJpaRepository.java`; `backend/src/main/java/com/allinedu/school/infrastructure/adapter/out/persistence/repository/UbicacionMatriculaJpaRepository.java`; `backend/src/main/java/com/allinedu/attendance/infrastructure/adapter/out/persistence/repository/RegistroAsistenciaJpaRepository.java` | Consultas sin N+1 y lectura de relaciones. |
| `@Transactional` | `backend/src/main/java/com/allinedu/attendance/infrastructure/adapter/out/persistence/AttendancePersistenceAdapter.java`; `backend/src/main/java/com/allinedu/drafting/infrastructure/adapter/out/persistence/DraftSaveAdapter.java`; `backend/src/main/java/com/allinedu/scheduling/infrastructure/config/TransactionalRescheduleUseCase.java` | Escrituras atómicas en la frontera de infraestructura. |
| `@ConfigurationProperties` | `backend/src/main/java/com/allinedu/identity/infrastructure/security/JwtProperties.java`; `backend/src/main/java/com/allinedu/assistant/infrastructure/config/MascotaProperties.java`; `llm-gateway/src/main/java/com/allinedu/gateway/provider/GeminiProperties.java` | Configuración tipada y validada. |
| Perfiles `default`, `local` y `test` | `backend/src/main/resources/application.properties`, `application-local.properties`; `backend/src/test/resources/application-test.properties` | Cambiar de base solo con configuración (Lab 11). |
| `@Cacheable` | `backend/src/main/java/com/allinedu/planning/infrastructure/adapter/out/persistence/CurriculumCatalog.java`; `backend/src/main/java/com/allinedu/shared/infrastructure/config/AppConfig.java` | Cachear el currículo, que se lee en cada sesión. |
| `@Async` | `backend/src/main/java/com/allinedu/drafting/infrastructure/adapter/out/async/AsyncBackgroundTaskAdapter.java`; `backend/src/main/java/com/allinedu/shared/infrastructure/config/AppConfig.java` | Preparar la unidad en lote sin bloquear la petición. |
| `@Retryable`, `@ConcurrencyLimit` y `@EnableResilientMethods` | `llm-gateway/src/main/java/com/allinedu/gateway/provider/GeminiProvider.java`; `llm-gateway/src/main/java/com/allinedu/gateway/config/GatewayConfig.java` | Reintentar saturación y limitar llamadas simultáneas a Gemini. |
| `@HttpExchange` + `@ImportHttpServices` | `backend/src/main/java/com/allinedu/drafting/infrastructure/adapter/out/llm/LlmGatewayClient.java`, `DraftingBeanConfig.java`; `backend/src/main/java/com/allinedu/assistant/infrastructure/adapter/out/mascota/MascotaClient.java`, `AssistantBeanConfig.java` | Clientes HTTP declarativos hacia los satélites. |
| `JdbcClient` | `backend/src/main/java/com/allinedu/planning/infrastructure/adapter/out/persistence/SessionJdbcAdapter.java`; `backend/src/main/java/com/allinedu/closure/infrastructure/adapter/out/persistence/ClosureJdbcAdapter.java` | Consultas SQL explícitas donde el modelo relacional no encaja con JPA. |
| JPA Auditing | `backend/src/main/java/com/allinedu/shared/infrastructure/config/AppConfig.java`; `backend/src/main/java/com/allinedu/attendance/infrastructure/adapter/out/persistence/entity/JornadaAsistenciaEntity.java` | `@CreatedDate` en las entidades de asistencia. |
| Actuator | `backend/build.gradle`, `llm-gateway/build.gradle`, `backend/src/main/resources/application.properties` | Healthchecks de Docker y endpoints de operación. |
| Micrometer | `backend/src/main/java/com/allinedu/drafting/infrastructure/adapter/out/llm/LlmGatewayDraftGenerator.java` | Timer de las generaciones del telar. |
| springdoc-openapi | `backend/build.gradle`, `backend/src/main/java/com/allinedu/shared/infrastructure/config/OpenApiConfig.java` | Swagger UI con autenticación Bearer. |
| Testcontainers + `@ServiceConnection` | `backend/src/test/java/com/allinedu/TestcontainersConfig.java` | PostgreSQL real en tests con las mismas migraciones. |
| `EnvironmentPostProcessor` | `backend/src/main/java/com/allinedu/shared/infrastructure/config/DotenvEnvironmentPostProcessor.java`; `llm-gateway/src/main/java/com/allinedu/gateway/config/DotenvEnvironmentPostProcessor.java` | Cargar `.env` respetando las comillas de los valores. |

## Roadmap

- Familia y dirección sobre el mismo core, con sus portales y reportes.
- APK nativa offline-first con Room, WorkManager y Hilt, empezando por el pase de lista.
- Spring Modulith para verificación de módulos y diagramas generados.
- Historial de la mascota en Redis.
- Un proveedor de IA compatible con OpenAI como plan B del `llm-gateway`.

Documentos: [DEMO](docs/DEMO.md), [ARQUITECTURA](docs/ARQUITECTURA.md), [PLAN](docs/PLAN.md) y
[PLAN2](docs/PLAN2.md).
