package com.allinedu.assistant.domain.model;

import com.allinedu.shared.domain.exception.BusinessRuleException;

/** Respuesta ya validada de la mascota. */
public record AssistantReply(String reply) {

    public AssistantReply {
        if (reply == null || reply.isBlank()) {
            throw new BusinessRuleException("La mascota no respondió.");
        }
    }
}
