package com.allinedu.assistant.infrastructure.adapter.in.rest;

import com.allinedu.assistant.domain.model.AssistantReply;
import com.allinedu.assistant.domain.port.in.AssistantUseCase;
import com.allinedu.identity.domain.model.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Chat con Titus. Solo docentes; la conversación vive en la mascota, no en el core. */
@RestController
@RequestMapping("/api/v1/assistant")
@Tag(name = "Mascota")
class AssistantController {

    private final AssistantUseCase assistant;

    AssistantController(AssistantUseCase assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/messages")
    @PreAuthorize("hasRole('DOCENTE')")
    @Operation(summary = "Hablar con Titus", description = "Envía el mensaje y la pantalla actual.")
    AssistantMessageResponse message(@AuthenticationPrincipal AuthenticatedUser user,
                                     @Valid @RequestBody AssistantMessageRequest request) {
        AssistantReply reply = assistant.reply(user.id(), user.name(), request.screen(), request.message());
        return new AssistantMessageResponse(reply.reply());
    }

    @DeleteMapping("/conversation")
    @PreAuthorize("hasRole('DOCENTE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Nueva conversación", description = "Borra el historial guardado en la mascota.")
    void reset(@AuthenticationPrincipal AuthenticatedUser user) {
        assistant.reset(user.id());
    }
}
