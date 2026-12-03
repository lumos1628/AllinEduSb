package com.allinedu.gateway.application;

import com.allinedu.gateway.provider.LlmProvider;
import com.allinedu.gateway.provider.LlmRequest;
import com.allinedu.gateway.provider.LlmResult;
import com.allinedu.gateway.provider.LlmTurn;
import com.allinedu.gateway.provider.ProviderBadResponseException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.resilience.retry.MethodRetryEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/**
 * Recorre la cadena de modelos y decide qué hacer con cada error. No arma prompts
 * ni conoce pedagogía: solo pide texto y aplica la política de respaldo.
 */
@Service
public class GenerationService {

    static final String NOT_CONFIGURED = "La generación no está configurada en el servidor.";
    static final String BUSY = "El generador está ocupado. Intenta de nuevo en un minuto.";
    static final String PROVIDER_ERROR = "El proveedor de IA no respondió bien.";

    private static final Logger log = LoggerFactory.getLogger(GenerationService.class);

    private final LlmProvider provider;

    /**
     * Cuenta los intentos reales que hace el proxy de @Retryable en este hilo.
     * Sin esto, el servicio solo vería una llamada por modelo y no podría informar
     * "attempts" con los reintentos incluidos.
     */
    private final ThreadLocal<Integer> retryFailures = ThreadLocal.withInitial(() -> 0);

    public GenerationService(LlmProvider provider) {
        this.provider = provider;
    }

    public GenerationResult generate(
            String system, String prompt, double temperature, JsonNode responseSchema, List<LlmTurn> history) {
        if (!provider.isConfigured()) {
            throw new GenerationNotConfiguredException(NOT_CONFIGURED);
        }

        long start = System.nanoTime();
        int attempts = 0;
        boolean providerFailed = false;
        LlmRequest request = new LlmRequest(system, prompt, temperature, responseSchema, history);

        for (String model : provider.models()) {
            retryFailures.set(0);
            try {
                LlmResult result = provider.generate(model, request);
                attempts += retryFailures.get() + 1;
                return new GenerationResult(result.text(), model, attempts, millisSince(start));
            } catch (HttpServerErrorException.ServiceUnavailable | HttpClientErrorException.TooManyRequests ex) {
                // El proxy ya agotó sus 2 reintentos: este modelo sigue saturado.
                attempts += Math.max(1, retryFailures.get());
                log.warn("El modelo {} sigue saturado tras los reintentos", model);
            } catch (ProviderBadResponseException | RestClientException ex) {
                // 400, 401, 500, red caída, respuesta sin texto... se pasa al siguiente modelo.
                attempts += Math.max(1, retryFailures.get());
                providerFailed = true;
                log.warn("El modelo {} no respondió bien: {}", model, ex.getMessage());
            } finally {
                retryFailures.remove();
            }
        }

        if (providerFailed) {
            throw new ProviderBadResponseException(PROVIDER_ERROR);
        }
        throw new GeneratorBusyException(BUSY);
    }

    /** @Retryable publica un evento por cada fallo real; los abortos finales no cuentan como intento. */
    @EventListener
    void countRetryFailure(MethodRetryEvent event) {
        if (!event.isRetryAborted()) {
            retryFailures.set(retryFailures.get() + 1);
        }
    }

    public GenerationStatus status() {
        return new GenerationStatus(provider.isConfigured(), provider.name(), provider.models());
    }

    private static long millisSince(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
