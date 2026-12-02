package com.allinedu.planning.infrastructure.adapter.in.rest;

import com.allinedu.planning.domain.model.UnitDocument;
import java.time.LocalDate;
import java.util.List;

public record UnitDocumentResponse(
        Long id,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        Info info,
        String situation,
        String guidingQuestion,
        String purpose,
        List<Approach> approaches,
        List<Area> areas) {

    public record Info(String ugel, String institution, String level, String grade, List<String> sections,
                       List<String> directors, List<String> subdirectors, List<String> teachers) {
    }

    public record Approach(String name, List<String> values, List<String> attitudes) {
    }

    public record Area(String name, List<Competency> competencies) {
    }

    public record Competency(Long id, String name, String purpose, String standard, List<String> capacities,
                             List<String> performances, List<String> criteria, String evidence,
                             List<Instrument> instruments) {
    }

    public record Instrument(String name, String type) {
    }

    static UnitDocumentResponse from(UnitDocument document) {
        var info = document.info();
        var responseInfo = new Info(info.ugel(), info.institution(), info.level(), info.grade(), info.sections(),
                info.directors(), info.subdirectors(), info.teachers());
        var approaches = document.approaches().stream()
                .map(a -> new Approach(a.name(), a.values(), a.attitudes()))
                .toList();
        var areas = document.areas().stream()
                .map(a -> new Area(a.name(), a.competencies().stream()
                        .map(c -> new Competency(c.id(), c.name(), c.purpose(), c.standard(), c.capacities(),
                                c.performances(), c.criteria(), c.evidence(),
                                c.instruments().stream().map(t -> new Instrument(t.name(), t.type())).toList()))
                        .toList()))
                .toList();
        return new UnitDocumentResponse(document.id(), document.title(), document.startDate(),
                document.endDate(), responseInfo, document.situation(), document.guidingQuestion(),
                document.purpose(), approaches, areas);
    }
}
