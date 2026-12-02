package com.allinedu.school.infrastructure.adapter.in.rest;

import com.allinedu.school.domain.model.Student;

public record StudentResponse(
        Long id,
        String name,
        String code) {

    static StudentResponse from(Student student) {
        return new StudentResponse(student.id(), student.name(), student.code());
    }
}
