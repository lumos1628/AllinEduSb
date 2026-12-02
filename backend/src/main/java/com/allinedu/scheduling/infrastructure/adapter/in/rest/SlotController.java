package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.planning.domain.port.in.SessionUseCase;
import com.allinedu.planning.infrastructure.adapter.in.rest.SessionDetailResponse;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.port.in.ClassOutcomeUseCase;
import com.allinedu.scheduling.domain.port.in.PrepareClassUseCase;
import com.allinedu.scheduling.domain.port.in.SlotUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sections/{sectionId}/slots/{slotId}")
@Tag(name = "Horario")
class SlotController {

    private final SlotUseCase slotUseCase;
    private final PrepareClassUseCase prepareClassUseCase;
    private final ClassOutcomeUseCase classOutcomeUseCase;
    private final SessionUseCase planningSessions;

    SlotController(SlotUseCase slotUseCase, PrepareClassUseCase prepareClassUseCase,
                   ClassOutcomeUseCase classOutcomeUseCase, SessionUseCase planningSessions) {
        this.slotUseCase = slotUseCase;
        this.prepareClassUseCase = prepareClassUseCase;
        this.classOutcomeUseCase = classOutcomeUseCase;
        this.planningSessions = planningSessions;
    }

    @GetMapping
    @Operation(summary = "Opciones para preparar una clase",
            description = "La unidad que cubre la fecha y las sesiones de su curso todavía sin fecha.")
    SlotOptionsResponse options(@AuthenticationPrincipal AuthenticatedUser user,
                                @PathVariable Long sectionId,
                                @PathVariable Long slotId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return SlotOptionsResponse.from(slotUseCase.getOptions(user.id(), sectionId, slotId, date));
    }

    @PostMapping("/session")
    @Operation(summary = "Preparar clase", description = "Asigna o crea la sesión de la clase.")
    SessionDetailResponse prepare(@AuthenticationPrincipal AuthenticatedUser user,
                                  @PathVariable Long sectionId,
                                  @PathVariable Long slotId,
                                  @Valid @RequestBody PrepareSlotRequest request) {
        Long sessionId = prepareClassUseCase.prepare(user.id(), sectionId, slotId, request.date(),
                request.sessionId());
        return SessionDetailResponse.from(planningSessions.getSession(user.id(), sessionId));
    }

    @PostMapping("/achieved")
    @Operation(summary = "Validar clase lograda", description = "Marca la clase como LOGRADA.")
    ClassOutcomeResponse achieved(@AuthenticationPrincipal AuthenticatedUser user,
                                  @PathVariable Long sectionId,
                                  @PathVariable Long slotId,
                                  @Valid @RequestBody ClassOutcomeRequest request) {
        ClassOutcome outcome = classOutcomeUseCase.markAchieved(user.id(), sectionId, slotId, request.date());
        return new ClassOutcomeResponse(outcome.name());
    }

    @DeleteMapping("/achieved")
    @Operation(summary = "Deshacer clase lograda", description = "Quita el resultado LOGRADA de la clase.")
    ClassOutcomeResponse undoAchieved(@AuthenticationPrincipal AuthenticatedUser user,
                                      @PathVariable Long sectionId,
                                      @PathVariable Long slotId,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        classOutcomeUseCase.clearAchieved(user.id(), sectionId, slotId, date);
        return new ClassOutcomeResponse(null);
    }
}
