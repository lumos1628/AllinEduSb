package com.allinedu.planning.domain.model;

import java.util.List;

/**
 * Contenido de una sesión propuesto por el telar. planning lo guarda como suyo:
 * actividades, evidencia, DUA y materiales nacen con origen GENERADA y sin aprobar
 * (Regla 0a). drafting no toca estas tablas: se lo pide por GeneratedContentUseCase.
 */
public record GeneratedContent(
        String evidence,
        List<Activity> activities,
        List<Dua> dua,
        List<Material> materials,
        Long concreteMaterialSourceId) {

    public GeneratedContent {
        activities = activities == null ? List.of() : List.copyOf(activities);
        dua = dua == null ? List.of() : List.copyOf(dua);
        materials = materials == null ? List.of() : List.copyOf(materials);
    }

    /** stepId: paso didáctico que trabaja la actividad, o null. */
    public record Activity(String moment, String title, String instructions, Integer minutes, Long stepId) {
    }

    /** principle: REPRESENTACION, ACCION_EXPRESION o COMPROMISO. */
    public record Dua(String principle, String text) {
    }

    public record Material(String name, Integer quantity, boolean required) {
    }
}
