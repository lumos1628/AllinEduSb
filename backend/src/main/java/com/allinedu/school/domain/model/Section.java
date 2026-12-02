package com.allinedu.school.domain.model;

import java.util.Objects;

public record Section(
        Long id,
        String nombre,
        String gradoNombre,
        String gradoCodigo) {

    public Section {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(gradoNombre, "gradoNombre");
        Objects.requireNonNull(gradoCodigo, "gradoCodigo");
    }

    public String descripcion() {
        return gradoNombre + " - " + nombre;
    }
}
