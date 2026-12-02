package com.allinedu.planning.domain.model;

import java.time.LocalDate;
import java.util.List;

public record UnitDocument(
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
}
