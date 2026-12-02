package com.allinedu.drafting.infrastructure.adapter.in.rest;

import com.allinedu.drafting.domain.port.in.DraftUseCase;
import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.planning.domain.port.in.SessionUseCase;
import com.allinedu.planning.infrastructure.adapter.in.rest.SessionDetailResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** El telar: borradores de sesión, preparación de la unidad, nudos y "Mi aula". */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Telar")
class DraftController {

    private final DraftUseCase drafts;
    private final SessionUseCase planningSessions;

    DraftController(DraftUseCase drafts, SessionUseCase planningSessions) {
        this.drafts = drafts;
        this.planningSessions = planningSessions;
    }

    @PostMapping("/sessions/{sessionId}/draft")
    @PreAuthorize("hasRole('DOCENTE')")
    @Operation(summary = "Generar borrador", description = "Propone o rehace la sesión completa.")
    SessionDetailResponse generate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long sessionId,
                                   @Valid @RequestBody(required = false) DraftRequest request) {
        drafts.generateDraft(user.id(), sessionId, request == null ? null : request.indications());
        return SessionDetailResponse.from(planningSessions.getSession(user.id(), sessionId));
    }

    @PutMapping("/sessions/{sessionId}/knots/{knotId}")
    @Operation(summary = "Responder nudo", description = "Acepta o pide cambiar lo que el borrador supuso.")
    SessionDetailResponse answerKnot(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long sessionId,
                                     @PathVariable Long knotId, @Valid @RequestBody KnotAnswerRequest request) {
        drafts.answerKnot(user.id(), sessionId, knotId, request.answer(), request.text(), request.remember());
        return SessionDetailResponse.from(planningSessions.getSession(user.id(), sessionId));
    }

    @PostMapping("/units/{unitId}/drafts")
    @PreAuthorize("hasRole('DOCENTE')")
    @Operation(summary = "Preparar unidad", description = "Genera en lote las sesiones sin secuencia.")
    DraftJobResponse prepareUnit(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long unitId) {
        return DraftJobResponse.from(drafts.prepareUnit(user.id(), unitId));
    }

    @GetMapping("/units/{unitId}/drafts")
    @Operation(summary = "Avance de la unidad", description = "Cómo va la preparación en lote.")
    DraftJobResponse unitJob(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long unitId) {
        return DraftJobResponse.from(drafts.getUnitJob(user.id(), unitId));
    }

    @GetMapping("/me/classroom")
    @Operation(summary = "Mi aula", description = "Contexto del aula y la comunidad para los borradores.")
    ClassroomResponse classroom(@AuthenticationPrincipal AuthenticatedUser user) {
        return new ClassroomResponse(drafts.getClassroom(user.id()));
    }

    @PutMapping("/me/classroom")
    @Operation(summary = "Guardar Mi aula", description = "Guarda lo que el docente cuenta de su aula.")
    ClassroomResponse saveClassroom(@AuthenticationPrincipal AuthenticatedUser user,
                                    @Valid @RequestBody ClassroomRequest request) {
        return new ClassroomResponse(drafts.saveClassroom(user.id(), request.text()));
    }
}
