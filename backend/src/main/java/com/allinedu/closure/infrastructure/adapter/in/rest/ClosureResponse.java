package com.allinedu.closure.infrastructure.adapter.in.rest;

import com.allinedu.closure.domain.model.BimesterClosure;
import java.time.LocalDate;
import java.util.List;

public record ClosureResponse(
        Long periodId,
        String periodName,
        LocalDate startDate,
        LocalDate endDate,
        List<Competency> competencies,
        List<Student> students,
        int pendingConclusions) {

    public record Competency(Long id, String name) {
    }

    public record Student(Long enrollmentId, String name, String code, List<Mark> marks) {
    }

    public record Mark(Long competencyId, String level, String previousLevel, String conclusion,
                       String recommendation, boolean missingConclusion) {
    }

    static ClosureResponse from(BimesterClosure closure) {
        var students = closure.students().stream()
                .map(student -> new Student(student.enrollmentId(), student.name(), student.code(),
                        student.marks().stream()
                                .map(mark -> new Mark(mark.competencyId(), mark.level(), mark.previousLevel(),
                                        mark.conclusion(), mark.recommendation(), mark.missingConclusion()))
                                .toList()))
                .toList();
        return new ClosureResponse(closure.period().id(), closure.period().name(),
                closure.period().startDate(), closure.period().endDate(),
                closure.competencies().stream()
                        .map(competency -> new Competency(competency.id(), competency.name())).toList(),
                students, closure.pendingConclusions());
    }
}
