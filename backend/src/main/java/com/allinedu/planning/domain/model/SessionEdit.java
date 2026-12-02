package com.allinedu.planning.domain.model;

import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.util.List;
import java.util.Set;

public record SessionEdit(
        String title,
        String purpose,
        Integer durationMinutes,
        String evidence,
        List<ActivityEdit> activities) {

    public static final Set<String> MOMENTS = Set.of("INICIO", "DESARROLLO", "CIERRE", "OTRO");

    public record ActivityEdit(Long id, String moment, String title, String instructions, Integer minutes) {
    }

    public void validate() {
        if (title == null || title.isBlank()) {
            throw new BusinessRuleException("La sesión necesita un título.");
        }
        if (durationMinutes != null && durationMinutes <= 0) {
            throw new BusinessRuleException("La duración debe ser mayor que cero.");
        }
        for (ActivityEdit activity : activities) {
            if (activity.moment() == null || !MOMENTS.contains(activity.moment())) {
                throw new BusinessRuleException("Cada actividad va en inicio, desarrollo o cierre.");
            }
            if (activity.instructions() == null || activity.instructions().isBlank()) {
                throw new BusinessRuleException("Cada actividad necesita su descripción.");
            }
            if (activity.minutes() != null && activity.minutes() <= 0) {
                throw new BusinessRuleException("Los minutos de una actividad deben ser mayores que cero.");
            }
        }
    }
}
