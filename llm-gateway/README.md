# llm-gateway

Microservicio anticorrupción (Lab S15). El core de AllinEdu le manda un pedido **neutro** de texto;
el gateway lo traduce a Gemini. Si mañana cambia el proveedor, solo cambia este proyecto.

No conoce pedagogía: no arma prompts del telar, no valida borradores ni sabe qué es una sesión.
Tampoco expone la API key en logs ni en respuestas.

## Contrato

`POST /v1/generate`

```json
{
  "system": "opcional",
  "prompt": "obligatorio, máx. 60000 caracteres",
  "temperature": 0.5,
  "responseSchema": { "type": "OBJECT", "properties": {} }
}
```

`temperature` es opcional (0..2, por defecto 0.5). `responseSchema` también: se pasa tal cual a Gemini.

Respuesta 200:

```json
{"text": "...", "model": "gemini-…", "attempts": 4, "durationMs": 1234}
```

`GET /v1/status` → `{"available": true, "provider": "gemini", "models": ["..."]}`.
`available` es `false` si falta `GEMINI_KEY` o la lista de modelos.

| Situación | Código | Mensaje |
|---|---|---|
| Sin API key / sin modelos | 503 | La generación no está configurada en el servidor. |
| Todos los modelos saturados (503/429) tras los reintentos | 503 | El generador está ocupado. Intenta de nuevo en un minuto. |
| Otro error del proveedor o respuesta sin texto | 502 | El proveedor de IA no respondió bien. |
| Body inválido | 400 | `ProblemDetail` con `error`, `message` y `fields`. |

Todos los errores usan `ProblemDetail` (RFC 9457) con los campos `error` y `message`.

## Configuración

| Variable | Por defecto |
|---|---|
| `GEMINI_KEY` | vacía (sin clave no se genera) |
| `GEMINI_MODELS` | `gemini-flash-lite-latest,gemini-3.5-flash-lite,gemini-3.1-flash-lite` |

En desarrollo el gateway reutiliza `../backend/.env` (ahí ya está `GEMINI_KEY`).
Reintentos: 2 por modelo ante 503/429 (3 intentos), esperando 3 s y 6 s. Timeouts: conexión 5 s, lectura 60 s.
Máximo 4 generaciones concurrentes para no saturar el plan gratuito.

## Correr

```bash
cd llm-gateway
./gradlew bootRun
```

Puerto `8081`. Health: `GET /actuator/health` (el componente `gemini` queda `OUT_OF_SERVICE` sin clave,
sin llamar a Gemini). Info: `GET /actuator/info`.

## Probar con curl

```bash
curl http://localhost:8081/v1/status

curl -s http://localhost:8081/v1/generate \
  -H 'Content-Type: application/json' \
  -d '{"prompt":"Escribe un saludo corto en español","temperature":0.5}'

curl -s http://localhost:8081/v1/generate \
  -H 'Content-Type: application/json' \
  -d '{"system":"Responde en español.","prompt":"Devuelve un objeto con un campo texto.","responseSchema":{"type":"OBJECT","properties":{"texto":{"type":"STRING"}},"required":["texto"]}}'

curl -i http://localhost:8081/actuator/health/gemini
```

Tests (nunca llaman a Gemini de verdad):

```bash
./gradlew test
```
