package com.allinedu.planning.domain.model;

import java.util.List;

public record Curriculum(
        String standard,
        List<String> capacities,
        List<String> performances) {
}
