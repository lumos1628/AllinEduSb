package com.allinedu.assistant.domain.port.out;

/** Contrato con el microservicio de la mascota, que vive en la red privada. */
public interface MascotaPort {

    String chat(String conversationId, String teacherFirstName, String screenDescription, String message);

    void forget(String conversationId);
}
