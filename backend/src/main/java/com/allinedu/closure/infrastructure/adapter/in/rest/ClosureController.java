package com.allinedu.closure.infrastructure.adapter.in.rest;

import com.allinedu.closure.domain.port.in.ClosureUseCase;
import com.allinedu.identity.domain.model.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sections/{sectionId}/closure")
@Tag(name = "Cierre de bimestre")
class ClosureController {

    private final ClosureUseCase closureUseCase;

    ClosureController(ClosureUseCase closureUseCase) {
        this.closureUseCase = closureUseCase;
    }

    @GetMapping
    @Operation(summary = "Cierre del bimestre", description = "Estudiantes, competencias y niveles del periodo abierto.")
    ClosureResponse closure(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long sectionId) {
        return ClosureResponse.from(closureUseCase.getClosure(user.id(), sectionId));
    }

    @PutMapping("/marks")
    @PreAuthorize("hasRole('DOCENTE')")
    @Operation(summary = "Registrar nivel", description = "Guarda el nivel de logro elegido por el docente.")
    ClosureResponse saveMark(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long sectionId,
                             @Valid @RequestBody MarkRequest request) {
        return ClosureResponse.from(closureUseCase.saveMark(user.id(), sectionId, request.toDomain()));
    }
}
