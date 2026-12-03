package com.allinedu.gateway.provider;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Adaptador de {@link LlmProvider} sobre Gemini. Solo transporte: arma el body
 * de generateContent y extrae el texto. No conoce prompts pedagógicos ni esquemas
 * del telar (eso vive en el core).
 */
public class GeminiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiProvider.class);

    private final GeminiProperties properties;
    private final RestClient client;
    private final JsonMapper json = JsonMapper.builder().build();

    public GeminiProvider(GeminiProperties properties, RestClient client) {
        this.properties = properties;
        this.client = client;
    }

    @Override
    public String name() {
        return "gemini";
    }

    @Override
    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @Override
    public List<String> models() {
        return properties.models();
    }

    @Override
    // @Retryable (resiliencia nativa de Spring Framework 7): reintenta SOLO saturación
    // (503/429), 2 veces (3 intentos), con espera exponencial de 3 s y 6 s. El proxy de
    // Spring aplica esto porque GeminiProvider es un bean; reemplaza el Thread.sleep del original.
    // El delay sale de propiedad para que los tests no esperen los 3 s reales.
    @Retryable(
            includes = {
                    HttpServerErrorException.ServiceUnavailable.class,
                    HttpClientErrorException.TooManyRequests.class
            },
            maxRetriesString = "${llm.gemini.retry-max-retries:2}",
            delayString = "${llm.gemini.retry-delay-ms:3000}",
            multiplierString = "${llm.gemini.retry-multiplier:2}")
    // @ConcurrencyLimit: el plan gratuito de Gemini se satura si se le mandan muchas
    // generaciones a la vez (preparar una unidad en lote dispara varias). 4 en paralelo.
    @ConcurrencyLimit(limitString = "${llm.gemini.max-concurrency:4}")
    public LlmResult generate(String model, LlmRequest request) {
        String response = client.post()
                .uri("/models/{model}:generateContent", model)
                .header("x-goog-api-key", properties.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body(request))
                .retrieve()
                .body(String.class);
        return new LlmResult(extractText(response));
    }

    private Map<String, Object> body(LlmRequest request) {
        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", request.temperature());
        // Solo se pide JSON cuando el core manda esquema; sin él, Gemini responde texto libre.
        if (request.responseSchema() != null && !request.responseSchema().isNull()) {
            generationConfig.put("responseMimeType", "application/json");
            generationConfig.put("responseSchema", request.responseSchema());
        }

        // Gemini llama "model" al asistente; el historial se envía antes del prompt.
        List<Map<String, Object>> contents = new ArrayList<>();
        request.history().forEach(turn -> contents.add(Map.of(
                "role", turn.role() == LlmTurn.Role.ASSISTANT ? "model" : "user",
                "parts", List.of(Map.of("text", turn.text())))));
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", request.prompt()))));

        Map<String, Object> body = new LinkedHashMap<>();
        if (request.system() != null && !request.system().isBlank()) {
            body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", request.system()))));
        }
        body.put("contents", contents);
        body.put("generationConfig", generationConfig);
        return body;
    }

    /** Gemini devuelve el texto en el último part del primer candidate. */
    private String extractText(String response) {
        if (response == null || response.isBlank()) {
            throw new ProviderBadResponseException("Gemini devolvió una respuesta vacía");
        }
        try {
            JsonNode candidates = json.readTree(response).path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                throw new ProviderBadResponseException("Gemini no devolvió candidates");
            }
            JsonNode parts = candidates.path(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                throw new ProviderBadResponseException("Gemini no devolvió parts");
            }
            String text = parts.path(parts.size() - 1).path("text").asString();
            if (text == null || text.isBlank()) {
                throw new ProviderBadResponseException("Gemini devolvió un texto vacío");
            }
            return text;
        } catch (JacksonException e) {
            throw new ProviderBadResponseException("Gemini devolvió un JSON inválido", e);
        }
    }
}
