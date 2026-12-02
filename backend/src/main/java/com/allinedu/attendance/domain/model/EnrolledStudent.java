package com.allinedu.attendance.domain.model;

import java.util.Objects;

public record EnrolledStudent(
        Long id,
        String name) {

    public EnrolledStudent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
    }
}
