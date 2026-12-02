package com.allinedu.school.infrastructure.adapter.in.rest;

import com.allinedu.school.domain.model.Section;

public record SectionResponse(
        Long id,
        String nombre,
        String grado,
        String descripcion) {

    static SectionResponse from(Section section) {
        return new SectionResponse(
                section.id(),
                section.nombre(),
                section.gradoNombre(),
                section.descripcion());
    }
}
