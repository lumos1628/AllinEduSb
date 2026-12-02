package com.allinedu.attendance.domain.model;

public enum EstadoAsistencia {
    PRESENTE,
    AUSENTE,
    TARDANZA;

    public static EstadoAsistencia fromPersisted(String value) {
        try {
            return valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalStateException("Estado de asistencia desconocido: " + value, ex);
        }
    }
}
