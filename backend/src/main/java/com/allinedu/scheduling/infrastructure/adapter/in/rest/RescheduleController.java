package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.scheduling.domain.port.in.RescheduleUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sections/{sectionId}/reschedules")
@Tag(name = "Horario")
class RescheduleController {

    private final RescheduleUseCase rescheduleUseCase;

    RescheduleController(RescheduleUseCase rescheduleUseCase) {
        this.rescheduleUseCase = rescheduleUseCase;
    }

    @PostMapping("/proposal")
    @Operation(summary = "Proponer reacomodo", description = "Calcula la propuesta sin cambiar ninguna fecha.")
    RescheduleProposalResponse proposal(@AuthenticationPrincipal AuthenticatedUser user,
                                        @org.springframework.web.bind.annotation.PathVariable Long sectionId,
                                        @Valid @RequestBody RescheduleRequest request) {
        return RescheduleProposalResponse.from(
                rescheduleUseCase.propose(user.id(), sectionId, request.toDomain()));
    }

    @PostMapping
    @Operation(summary = "Decidir reacomodo", description = "Aplica o descarta la propuesta.")
    RescheduleProposalResponse decide(@AuthenticationPrincipal AuthenticatedUser user,
                                      @org.springframework.web.bind.annotation.PathVariable Long sectionId,
                                      @Valid @RequestBody RescheduleDecisionRequest request) {
        return RescheduleProposalResponse.from(rescheduleUseCase.decide(user.id(), sectionId,
                request.proposal().toDomain(), request.apply(), request.shownAt()));
    }
}
