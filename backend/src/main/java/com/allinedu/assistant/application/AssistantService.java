package com.allinedu.assistant.application;

import com.allinedu.assistant.domain.model.AssistantReply;
import com.allinedu.assistant.domain.model.AssistantScreen;
import com.allinedu.assistant.domain.port.in.AssistantUseCase;
import com.allinedu.assistant.domain.port.out.MascotaPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;

/**
 * Arma lo poco que la mascota puede saber. Java puro: las reglas y la privacidad
 * viven aquí, no en el adaptador HTTP.
 */
public class AssistantService implements AssistantUseCase {

    static final int MESSAGE_MAX = 1000;

    private final MascotaPort mascota;

    public AssistantService(MascotaPort mascota) {
        this.mascota = mascota;
    }

    @Override
    public AssistantReply reply(Long teacherId, String teacherName, String screen, String message) {
        String text = message == null ? "" : message.trim();
        if (text.isEmpty()) {
            throw new BusinessRuleException("Escribe un mensaje para Titus.");
        }
        if (text.length() > MESSAGE_MAX) {
            throw new BusinessRuleException("El mensaje no puede superar los 1000 caracteres.");
        }
        AssistantScreen pantalla = AssistantScreen.fromCode(screen)
                .orElseThrow(() -> new BusinessRuleException("La pantalla no es válida."));

        // Privacidad: solo salen la pantalla, el primer nombre y el mensaje. Nunca ids de
        // secciones, estudiantes ni otros datos del core.
        String respuesta = mascota.chat("docente-" + teacherId, firstName(teacherName),
                pantalla.description(), text);
        return new AssistantReply(respuesta);
    }

    @Override
    public void reset(Long teacherId) {
        mascota.forget("docente-" + teacherId);
    }

    private static String firstName(String teacherName) {
        if (teacherName == null || teacherName.isBlank()) {
            return "docente";
        }
        return teacherName.trim().split("\\s+")[0];
    }
}
