package com.allinedu.planning.domain.model;

import java.util.Set;

public record Knot(Long id, String type, String question, String fragment, String state, String answer) {

    public static final String MINUTES = "MINUTOS";
    public static final String STEPS = "PASOS";
    public static final String CRITERIA = "CRITERIOS";
    public static final String MATERIAL = "MATERIAL";
    public static final String ASSUMPTION = "SUPUESTO";

    public static final String PENDING = "PENDIENTE";
    public static final String ACCEPTED = "ACEPTADO";
    public static final String CHANGE = "CAMBIO";

    public static final Set<String> ANSWERS = Set.of(ACCEPTED, CHANGE);

    public static Knot open(String type, String question, String fragment) {
        return new Knot(null, type, question, fragment, PENDING, null);
    }

    public boolean isPending() {
        return PENDING.equals(state);
    }

    public boolean isRuleBased() {
        return !ASSUMPTION.equals(type);
    }

    public String asIndication() {
        String base = question.endsWith(".") ? question : question + ".";
        return answer == null || answer.isBlank()
                ? base + " La docente pidió cambiarlo."
                : base + " La docente pidió: " + answer.trim();
    }
}
