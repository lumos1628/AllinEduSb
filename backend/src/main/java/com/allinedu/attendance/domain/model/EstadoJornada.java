package com.allinedu.attendance.domain.model;

public enum EstadoJornada {
    BORRADOR,
    CONFIRMADA;

    public static EstadoJornada fromPersisted(String value) {
        try {
            return valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalStateException("Estado de jornada desconocido: " + value, ex);
        }
    }
}
