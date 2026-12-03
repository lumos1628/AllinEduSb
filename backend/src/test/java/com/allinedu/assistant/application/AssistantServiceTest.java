package com.allinedu.assistant.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.assistant.domain.model.AssistantReply;
import com.allinedu.assistant.domain.model.AssistantScreen;
import com.allinedu.assistant.domain.port.out.MascotaPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AssistantServiceTest {

    private final FakeMascota mascota = new FakeMascota();
    private final AssistantService service = new AssistantService(mascota);

    @Test
    void envia_solo_pantalla_primer_nombre_y_mensaje_sin_espacios() {
        AssistantReply reply = service.reply(42L, "Rosa María Quispe", "class",
                "  ¿Cómo cierro la clase?  ");

        assertThat(reply.reply()).isEqualTo("respuesta de Titus");
        assertThat(mascota.calls).containsExactly(new Call("docente-42", "Rosa",
                AssistantScreen.CLASS.description(), "¿Cómo cierro la clase?"));
    }

    @Test
    void rechaza_mensaje_vacio_largo_y_pantalla_invalida() {
        assertThatThrownBy(() -> service.reply(42L, "Rosa", "home", "   "))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.reply(42L, "Rosa", "home", "x".repeat(1001)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.reply(42L, "Rosa", "hackeo", "Hola"))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(mascota.calls).isEmpty();
    }

    @Test
    void sin_nombre_usa_docente() {
        service.reply(42L, null, "home", "Hola");

        assertThat(mascota.calls).containsExactly(new Call("docente-42", "docente",
                AssistantScreen.HOME.description(), "Hola"));
    }

    @Test
    void reset_borra_la_conversacion_del_docente() {
        service.reset(42L);

        assertThat(mascota.forgotten).containsExactly("docente-42");
    }

    private static final class FakeMascota implements MascotaPort {

        private final List<Call> calls = new ArrayList<>();
        private final List<String> forgotten = new ArrayList<>();

        @Override
        public String chat(String conversationId, String teacherFirstName, String screenDescription, String message) {
            calls.add(new Call(conversationId, teacherFirstName, screenDescription, message));
            return "respuesta de Titus";
        }

        @Override
        public void forget(String conversationId) {
            forgotten.add(conversationId);
        }
    }

    private record Call(String conversationId, String teacherFirstName, String screenDescription, String message) {
    }
}
