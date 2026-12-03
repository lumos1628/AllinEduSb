package com.allinedu.assistant.infrastructure.adapter.out.mascota;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * Contrato del microservicio de la mascota (Go). Es el único lugar del core que
 * conoce sus rutas; el resto habla con MascotaPort.
 */
@HttpExchange
public interface MascotaClient {

    @PostExchange("/v1/chat")
    ChatResponse chat(@RequestBody ChatRequest request);

    @DeleteExchange("/v1/chat/{conversationId}")
    void forget(@PathVariable String conversationId);

    record ChatRequest(String conversationId, String teacherName, String screen, String message) {
    }

    record ChatResponse(String reply) {
    }
}
