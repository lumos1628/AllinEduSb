package com.allinedu.assistant.infrastructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.assistant.domain.model.AssistantScreen;
import com.allinedu.assistant.domain.port.out.MascotaPort;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.school.SchoolTestData;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, AssistantFlowIntegrationTest.FakeMascotaConfig.class})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AssistantFlowIntegrationTest {

    private static final String UNAVAILABLE = "Titus está descansando. Intenta en un momento.";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    FakeMascotaPort mascota;

    long docenteId;
    String tokenDocente;
    String tokenSecretaria;

    @BeforeAll
    void preparar() throws Exception {
        SchoolTestData school = new SchoolTestData(jdbc);
        IdentityTestData identities = new IdentityTestData(jdbc);

        docenteId = school.cuenta("Rosa María", "Quispe", "mascota.docente@test.allinedu");
        identities.rol(docenteId, "DOCENTE");
        tokenDocente = login("mascota.docente@test.allinedu");

        long secretaria = school.cuenta("Secre", "Taria", "mascota.secretaria@test.allinedu");
        identities.rol(secretaria, "SECRETARIA");
        tokenSecretaria = login("mascota.secretaria@test.allinedu");
    }

    @BeforeEach
    void limpiar() {
        mascota.resetState();
    }

    @Test
    void docente_con_token_recibe_la_respuesta() throws Exception {
        mvc.perform(post("/api/v1/assistant/messages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"  ¿Cómo cierro la clase?  ","screen":"class"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Hola, soy Titus"));

        assertThat(mascota.calls).containsExactly(new Call("docente-" + docenteId, "Rosa",
                AssistantScreen.CLASS.description(), "¿Cómo cierro la clase?"));
    }

    @Test
    void sin_token_responde_401() throws Exception {
        mvc.perform(post("/api/v1/assistant/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Hola","screen":"home"}"""))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void un_rol_que_no_es_docente_recibe_403() throws Exception {
        mvc.perform(post("/api/v1/assistant/messages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenSecretaria)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Hola","screen":"home"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void mensaje_vacio_y_pantalla_invalida_responden_400() throws Exception {
        mvc.perform(post("/api/v1/assistant/messages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"   ","screen":"home"}"""))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/assistant/messages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Hola","screen":"hackeo"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void si_la_mascota_no_esta_disponible_responde_503() throws Exception {
        mascota.unavailable();

        mvc.perform(post("/api/v1/assistant/messages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Hola","screen":"home"}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value(503))
                .andExpect(jsonPath("$.message").value(UNAVAILABLE));
    }

    @Test
    void borrar_la_conversacion_responde_204() throws Exception {
        mvc.perform(delete("/api/v1/assistant/conversation")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente))
                .andExpect(status().isNoContent());

        assertThat(mascota.forgotten).containsExactly("docente-" + docenteId);
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}""".formatted(email, SchoolTestData.CLAVE)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    record Call(String conversationId, String teacherFirstName, String screenDescription, String message) {
    }

    static class FakeMascotaPort implements MascotaPort {

        final List<Call> calls = new CopyOnWriteArrayList<>();
        final List<String> forgotten = new CopyOnWriteArrayList<>();

        private volatile String reply = "Hola, soy Titus";
        private volatile boolean unavailable;

        @Override
        public String chat(String conversationId, String teacherFirstName, String screenDescription, String message) {
            if (unavailable) {
                throw new GeneratorUnavailableException(UNAVAILABLE);
            }
            calls.add(new Call(conversationId, teacherFirstName, screenDescription, message));
            return reply;
        }

        @Override
        public void forget(String conversationId) {
            forgotten.add(conversationId);
        }

        void unavailable() {
            unavailable = true;
        }

        void resetState() {
            calls.clear();
            forgotten.clear();
            reply = "Hola, soy Titus";
            unavailable = false;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeMascotaConfig {

        @Bean
        @Primary
        FakeMascotaPort fakeMascota() {
            return new FakeMascotaPort();
        }
    }
}
