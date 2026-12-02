package com.allinedu.scheduling.domain.model;

import java.util.List;

public record UnscheduledSession(
        Long id,
        int number,
        String title,
        String purpose,
        String status,
        List<String> competencies,
        int activities,
        int openKnots) {

    public boolean approved() {
        return "PUBLICADA".equals(status);
    }
}
