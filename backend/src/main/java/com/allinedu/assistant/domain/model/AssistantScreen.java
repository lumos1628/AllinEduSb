package com.allinedu.assistant.domain.model;

import java.util.Optional;

/**
 * Pantallas que la mascota puede conocer. El servidor decide qué contexto existe:
 * el cliente manda un código, nunca texto libre.
 */
public enum AssistantScreen {
    HOME("el escritorio con la semana del docente"),
    ATTENDANCE("el pase de lista de una sección"),
    UNIT("las semanas de una unidad de aprendizaje"),
    SESSION("el documento de una sesión de aprendizaje"),
    SLOT("la preparación de una clase del horario"),
    CLASS("una clase del día, donde se marca si se logró"),
    INSTRUMENT("el instrumento de evaluación de una sesión"),
    CLOSURE("el cierre de bimestre con los niveles de logro");

    private final String description;

    AssistantScreen(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public static Optional<AssistantScreen> fromCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        for (AssistantScreen screen : values()) {
            if (screen.name().equalsIgnoreCase(code)) {
                return Optional.of(screen);
            }
        }
        return Optional.empty();
    }
}
