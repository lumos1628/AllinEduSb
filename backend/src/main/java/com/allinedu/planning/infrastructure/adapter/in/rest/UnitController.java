package com.allinedu.planning.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.planning.domain.port.in.UnitUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/units")
@Tag(name = "Planificación")
class UnitController {

    private final UnitUseCase unitUseCase;

    UnitController(UnitUseCase unitUseCase) {
        this.unitUseCase = unitUseCase;
    }

    @GetMapping("/{unitId}")
    @Operation(summary = "Unidad", description = "La unidad con sus competencias y sesiones.")
    UnitDetailResponse unit(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long unitId) {
        return UnitDetailResponse.from(unitUseCase.getUnit(user.id(), unitId));
    }

    @GetMapping("/{unitId}/document")
    @Operation(summary = "Documento de la unidad",
            description = "La unidad como documento: datos informativos, enfoques y competencias por área.")
    UnitDocumentResponse document(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long unitId) {
        return UnitDocumentResponse.from(unitUseCase.getUnitDocument(user.id(), unitId));
    }
}
