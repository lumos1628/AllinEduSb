package com.allinedu.school.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.AuthenticatedUser;
import com.allinedu.school.domain.port.in.SectionUseCase;
import com.allinedu.school.domain.port.in.StudentUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sections")
@Tag(name = "Secciones")
class SectionController {

    private final SectionUseCase sectionUseCase;
    private final StudentUseCase studentUseCase;

    SectionController(SectionUseCase sectionUseCase, StudentUseCase studentUseCase) {
        this.sectionUseCase = sectionUseCase;
        this.studentUseCase = studentUseCase;
    }

    @GetMapping("/me")
    @Operation(summary = "Mis secciones", description = "Las secciones asignadas al usuario autenticado.")
    List<SectionResponse> mySections(@AuthenticationPrincipal AuthenticatedUser user) {
        return sectionUseCase.mySections(user.id()).stream()
                .map(SectionResponse::from)
                .toList();
    }

    @GetMapping("/{sectionId}/students")
    @Operation(summary = "Estudiantes de una sección",
            description = "Solo si la sección está asignada al usuario autenticado.")
    List<StudentResponse> students(@AuthenticationPrincipal AuthenticatedUser user,
                                   @PathVariable Long sectionId) {
        return studentUseCase.studentsOfSection(user.id(), sectionId).stream()
                .map(StudentResponse::from)
                .toList();
    }
}
