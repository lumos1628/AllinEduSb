# Todo AllinEdu con Docker Compose

Lab 12 (cada servicio en su contenedor, red privada y variables de entorno) y Lab 13
(Dockerfiles multietapa). No necesita Supabase ni la red del instituto.

## Requisitos

- Docker Engine con Compose v2 (`docker compose version`).
- Puertos libres en el host: 8000, 8080, 8081 y 54330 (o cámbialos en `.env`).

## Levantar

```bash
cp .env.example .env
# completa JWT_SECRET (openssl rand -hex 32); GEMINI_KEY es opcional
docker compose up --build
```

La primera vez, el volumen de Postgres se crea vacío y el contenedor aplica **todas**
las migraciones y semillas de `supabase/` (misma secuencia que `aplicar_local.sh`).
Después queda guardado en el volumen: reiniciar no vuelve a sembrar.

| Servicio | URL en el host | Para qué |
|---|---|---|
| web | http://localhost:8000 | la SPA (Nginx) |
| backend | http://localhost:8080 | API `/api/v1/...` y Actuator |
| llm-gateway | http://localhost:8081 | generación neutra para el telar |
| postgres | localhost:54330 | inspección con `psql`; el host no lo necesita |

Los servicios se hablan por nombre dentro de la red privada del compose
(`backend`, `postgres`, `llm-gateway`), nunca por `localhost`.

## Cuenta de demo

La contraseña es `ALLINEDU_DEMO_PASSWORD` de `.env` (`demo123` por defecto).

- `tutor.4b@allinedu.test` — docente de 4.º B, protagonista del prototipo.
- `tutor.5a@allinedu.test` — docente modelo de 5.º A, con su unidad completa.

## Reiniciar la base

```bash
docker compose down -v   # borra el volumen: el próximo up vuelve a migrar y sembrar
docker compose up --build
```

> **Antes de una demostración, reinicia la base.** La docente modelo marca como
> logradas las clases anteriores a *hoy*, y ese "hoy" se fija cuando se crea el volumen.
> Si la base se creó hace días, las clases de esos días aparecen sin validar.

## Usar Supabase en vez del Postgres local

Descomenta y completa en `.env`:

```dotenv
DB_URL=jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:6543/postgres?prepareThreshold=0
DB_USER=...
DB_PASSWORD=...
```

El puerto 6543 es el pooler en modo transacción. El contenedor `postgres` del compose
sigue existiendo pero el backend deja de usarlo.

## Apagar solo la IA

```bash
docker compose stop llm-gateway
```

El login, la semana y la planificación siguen funcionando; el telar avisa que la
generación no está disponible. Para volver a levantarlo: `docker compose start llm-gateway`.

## Apagar todo

```bash
docker compose down
```
