package com.allinedu.scheduling.domain.model;

public record CourseSession(Long id, int number, int total, String title) {

    public boolean isDefined() {
        return id != null;
    }
}
