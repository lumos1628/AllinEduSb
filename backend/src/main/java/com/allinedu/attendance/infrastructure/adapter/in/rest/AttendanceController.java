package com.allinedu.attendance.infrastructure.adapter.in.rest;

import com.allinedu.attendance.domain.port.in.AttendanceUseCase;
import com.allinedu.identity.domain.model.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sections/{sectionId}/attendance")
@Tag(name = "Asistencia")
class AttendanceController {

    private final AttendanceUseCase attendanceUseCase;

    AttendanceController(AttendanceUseCase attendanceUseCase) {
        this.attendanceUseCase = attendanceUseCase;
    }

    @PostMapping
    @Operation(summary = "Tomar asistencia",
            description = "Confirma la asistencia de la sección en la fecha indicada.")
    List<AttendanceResponse> save(@AuthenticationPrincipal AuthenticatedUser user,
                                  @PathVariable Long sectionId,
                                  @Valid @RequestBody AttendanceRequest request) {
        return attendanceUseCase.takeAttendance(user.id(), sectionId, request.date(), request.toMarks()).stream()
                .map(AttendanceResponse::from)
                .toList();
    }

    @GetMapping
    @Operation(summary = "Consultar asistencia",
            description = "La asistencia guardada de la sección en la fecha indicada.")
    List<AttendanceResponse> get(@AuthenticationPrincipal AuthenticatedUser user,
                                 @PathVariable Long sectionId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return attendanceUseCase.getAttendance(user.id(), sectionId, date).stream()
                .map(AttendanceResponse::from)
                .toList();
    }
}
