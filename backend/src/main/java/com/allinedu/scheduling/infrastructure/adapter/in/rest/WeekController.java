package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.scheduling.domain.port.in.WeekUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sections/{sectionId}/week")
@Tag(name = "Horario")
class WeekController {

    private final WeekUseCase weekUseCase;

    WeekController(WeekUseCase weekUseCase) {
        this.weekUseCase = weekUseCase;
    }

    @GetMapping
    @Operation(summary = "Semana de la sección",
            description = "Bloques de la semana, con la sesión de cada clase y la unidad en curso.")
    WeekResponse week(@AuthenticationPrincipal AuthenticatedUser user,
                      @PathVariable Long sectionId,
                      @RequestParam(required = false)
                      @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return WeekResponse.from(weekUseCase.getWeek(user.id(), sectionId, date));
    }
}
