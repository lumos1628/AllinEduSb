package com.allinedu.closure.domain.model;

public enum AchievementLevel {
    AD, A, B, C;

    public boolean requiresConclusionInPrimary() {
        return this == B || this == C;
    }
}
