package com.allinedu.planning.infrastructure.adapter.in.rest;

import com.allinedu.planning.domain.model.SessionDetail;
import java.time.Instant;
import java.util.List;

public record SessionDetailResponse(
        Long id,
        Long unitId,
        String unitTitle,
        int number,
        String title,
        String purpose,
        Integer durationMinutes,
        boolean approved,
        boolean generated,
        Instant editedAt,
        Instant approvedAt,
        List<String> competencies,
        List<String> criteria,
        List<Evidence> evidences,
        Instrument instrument,
        List<Note> dua,
        List<Note> approaches,
        List<Material> materials,
        List<Activity> activities,
        boolean regenerable,
        List<Knot> knots) {

    public record Evidence(String description, String format) {
    }

    public record Instrument(String name, String type, List<Criterion> criteria) {
    }

    public record Criterion(String description, List<Level> levels) {
    }

    public record Level(String code, String description) {
    }

    public record Note(String title, String text, boolean generated) {
    }

    public record Material(String name, Integer quantity, boolean required, String description, boolean generated) {
    }

    public record Knot(Long id, String type, String question, String fragment, String state, String answer) {
    }

    public record Activity(Long id, int order, String moment, String title, String instructions, Integer minutes,
                           boolean generated) {
    }

    public static SessionDetailResponse from(SessionDetail session) {
        var instrument = session.instrument() == null ? null : new Instrument(
                session.instrument().name(), session.instrument().type(),
                session.instrument().criteria().stream()
                        .map(c -> new Criterion(c.description(),
                                c.levels().stream()
                                        .map(l -> new Level(l.code(), l.description()))
                                        .toList()))
                        .toList());
        return new SessionDetailResponse(
                session.id(), session.unitId(), session.unitTitle(), session.number(), session.title(),
                session.purpose(), session.durationMinutes(), !session.isDraft(), session.generated(),
                session.editedAt(), session.approvedAt(), session.competencies(), session.criteria(),
                session.evidences().stream()
                        .map(e -> new Evidence(e.description(), e.format())).toList(),
                instrument,
                session.dua().stream().map(n -> new Note(n.title(), n.text(), n.generated())).toList(),
                session.approaches().stream().map(n -> new Note(n.title(), n.text(), n.generated())).toList(),
                session.materials().stream()
                        .map(m -> new Material(m.name(), m.quantity(), "OBLIGATORIO".equals(m.character()),
                                m.description(), m.generated()))
                        .toList(),
                session.activities().stream()
                        .map(a -> new Activity(a.id(), a.order(), a.moment(), a.title(), a.instructions(),
                                a.minutes(), a.generated()))
                        .toList(),
                !session.hasTeacherWriting(),
                session.knots().stream()
                        .map(k -> new Knot(k.id(), k.type(), k.question(), k.fragment(), k.state(), k.answer()))
                        .toList());
    }
}
