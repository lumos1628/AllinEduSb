package com.allinedu.school.domain.model;

import java.util.Objects;

public record Student(
        Long id,
        String name,
        String code) {

    public Student {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(code, "code");
    }
}
