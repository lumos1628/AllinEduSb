package com.allinedu.drafting.infrastructure.adapter.out.llm;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.port.out.SessionDraftGeneratorPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

/**
 * Traduce el puerto del telar al contrato neutro del llm-gateway. El core no sabe
 * que detrás hay Gemini: solo pide texto y recibe un JSON con schema.
 */
public class LlmGatewayDraftGenerator implements SessionDraftGeneratorPort {

    static final String NOT_CONFIGURED = "La generación de borradores no está configurada en el servidor.";
    static final String BUSY = "El generador está ocupado o no respondió bien. Intenta de nuevo en un minuto.";
    static final String INCOMPLETE = "El borrador llegó incompleto. Intenta de nuevo.";
    static final String TIMER = "allinedu.telar.generacion";

    private static final Logger log = LoggerFactory.getLogger(LlmGatewayDraftGenerator.class);

    private final LlmGatewayClient client;
    private final MeterRegistry meters;

    public LlmGatewayDraftGenerator(LlmGatewayClient client, MeterRegistry meters) {
        this.client = client;
        this.meters = meters;
    }

    @Override
    public boolean isAvailable() {
        try {
            LlmGatewayClient.StatusResponse status = client.status();
            if (status == null || !status.available()) {
                throw new BusinessRuleException(NOT_CONFIGURED);
            }
            return true;
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (RestClientException ex) {
            // Gateway caído o timeout: para el docente es el mismo "ocupado" (503).
            throw new GeneratorUnavailableException(BUSY);
        }
    }

    @Override
    public GeneratedDraft generate(DraftContext context) {
        long start = System.nanoTime();
        try {
            LlmGatewayClient.GenerateResponse response = client.generate(new LlmGatewayClient.GenerateRequest(
                    TelarPrompt.SYSTEM, TelarPrompt.prompt(context), 0.5, TelarPrompt.SCHEMA));
            GeneratedDraft draft = DraftJsonParser.parse(response.text(), response.model());
            record(draft.isUsable() ? "ok" : "incompleto", start);
            return draft;
        } catch (HttpClientErrorException ex) {
            // Un 4xx del gateway significa que el CORE le mandó un pedido inválido (p. ej. un prompt
            // demasiado largo): es un error del sistema, no de configuración. Se registra para
            // corregirlo y la docente ve el mismo "ocupado" que con cualquier otra falla.
            record("error", start);
            log.error("El llm-gateway rechazó el pedido del telar ({}): {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new GeneratorUnavailableException(BUSY);
        } catch (RestClientException ex) {
            // 502/503 del gateway y problemas de red: misma respuesta 503 para el core.
            record("error", start);
            throw new GeneratorUnavailableException(BUSY);
        } catch (RuntimeException ex) {
            // JSON inválido del proveedor: el borrador no sirve.
            record("incompleto", start);
            throw new GeneratorUnavailableException(INCOMPLETE);
        }
    }

    private void record(String result, long startNanos) {
        meters.timer(TIMER, "resultado", result).record(System.nanoTime() - startNanos, TimeUnit.NANOSECONDS);
    }
}
