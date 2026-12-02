package com.allinedu.planning.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.planning.domain.port.in.SessionUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessions")
@Tag(name = "Planificación")
class SessionController {

    private final SessionUseCase sessionUseCase;

    SessionController(SessionUseCase sessionUseCase) {
        this.sessionUseCase = sessionUseCase;
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Sesión", description = "La sesión completa con su secuencia didáctica.")
    SessionDetailResponse session(@AuthenticationPrincipal AuthenticatedUser user,
                                  @PathVariable Long sessionId) {
        return SessionDetailResponse.from(sessionUseCase.getSession(user.id(), sessionId));
    }

    @PutMapping("/{sessionId}")
    @Operation(summary = "Editar sesión", description = "Guarda los cambios del docente en la sesión.")
    SessionDetailResponse update(@AuthenticationPrincipal AuthenticatedUser user,
                                 @PathVariable Long sessionId,
                                 @Valid @RequestBody SessionUpdateRequest request) {
        return SessionDetailResponse.from(
                sessionUseCase.updateSession(user.id(), sessionId, request.toDomain()));
    }

    @PostMapping("/{sessionId}/approval")
    @Operation(summary = "Aprobar sesión", description = "Marca la sesión como aprobada por el docente.")
    SessionDetailResponse approve(@AuthenticationPrincipal AuthenticatedUser user,
                                  @PathVariable Long sessionId) {
        return SessionDetailResponse.from(sessionUseCase.approveSession(user.id(), sessionId));
    }
}
