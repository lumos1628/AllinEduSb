package com.allinedu.assistant.infrastructure.adapter.out.mascota;

import com.allinedu.assistant.domain.port.out.MascotaPort;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;

/**
 * Traduce el puerto de la mascota a HTTP. Cualquier falla se vuelve un 503 del core;
 * el detalle queda en el log, sin el mensaje del docente.
 */
public class MascotaHttpAdapter implements MascotaPort {

    static final String UNAVAILABLE = "Titus está descansando. Intenta en un momento.";

    private static final Logger log = LoggerFactory.getLogger(MascotaHttpAdapter.class);

    private final MascotaClient client;

    public MascotaHttpAdapter(MascotaClient client) {
        this.client = client;
    }

    @Override
    public String chat(String conversationId, String teacherFirstName, String screenDescription, String message) {
        try {
            MascotaClient.ChatResponse response = client.chat(new MascotaClient.ChatRequest(
                    conversationId, teacherFirstName, screenDescription, message));
            if (response == null || response.reply() == null || response.reply().isBlank()) {
                log.warn("La mascota respondió sin texto para la conversación {}", conversationId);
                throw new GeneratorUnavailableException(UNAVAILABLE);
            }
            return response.reply();
        } catch (RestClientException ex) {
            // Solo el estado y el tipo: el mensaje del docente no debe quedar en los logs.
            log.warn("La mascota no respondió para la conversación {}: {}", conversationId,
                    ex.getClass().getSimpleName());
            throw new GeneratorUnavailableException(UNAVAILABLE);
        }
    }

    @Override
    public void forget(String conversationId) {
        try {
            client.forget(conversationId);
        } catch (RestClientException ex) {
            // Reiniciar es best-effort: si falla, no rompemos el reset del docente.
            log.warn("No se pudo borrar la conversación {}: {}", conversationId, ex.getClass().getSimpleName());
        }
    }
}
