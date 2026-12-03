package com.allinedu.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.gateway.support.GeminiMockConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "llm.gemini.api-key=test-secret-key",
        "llm.gemini.models=model-a,model-b",
        "llm.gemini.base-url=https://gemini.test/v1beta",
        "llm.gemini.retry-delay-ms=1",
        "llm.gemini.retry-multiplier=1"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(GeminiMockConfig.class)
class GenerationFlowIntegrationTest {

    private static final String BASE_URL = "https://gemini.test/v1beta";
    private static final String MODEL_A_URL = BASE_URL + "/models/model-a:generateContent";
    private static final String MODEL_B_URL = BASE_URL + "/models/model-b:generateContent";

    @Autowired
    MockMvc mvc;

    @Autowired
    MockRestServiceServer server;

    @BeforeEach
    void clearExpectations() {
        server.reset();
    }

    @AfterEach
    void verifyExpectations() {
        server.verify();
    }

    @Test
    void si_el_primer_modelo_responde_503_tres_veces_usa_el_segundo_y_cuenta_cuatro_intentos() throws Exception {
        server.expect(times(3), requestTo(MODEL_A_URL))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(MODEL_B_URL))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"texto de respaldo"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("texto de respaldo"))
                .andExpect(jsonPath("$.model").value("model-b"))
                .andExpect(jsonPath("$.attempts").value(4))
                .andExpect(jsonPath("$.durationMs").isNumber());
    }

    @Test
    void un_400_del_primer_modelo_no_se_reintenta_y_pasa_al_siguiente() throws Exception {
        server.expect(requestTo(MODEL_A_URL))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));
        server.expect(requestTo(MODEL_B_URL))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"otro modelo"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("model-b"))
                .andExpect(jsonPath("$.attempts").value(2));
    }

    @Test
    void si_todos_los_modelos_estan_saturados_responde_503_con_su_mensaje() throws Exception {
        server.expect(times(3), requestTo(MODEL_A_URL))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(times(3), requestTo(MODEL_B_URL))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value(503))
                .andExpect(jsonPath("$.message").value(
                        "El generador está ocupado. Intenta de nuevo en un minuto."));
    }

    @Test
    void si_todos_los_modelos_dan_otro_error_responde_502_sin_filtrar_la_clave() throws Exception {
        server.expect(requestTo(MODEL_A_URL))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));
        server.expect(requestTo(MODEL_B_URL))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        String body = mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value(502))
                .andExpect(jsonPath("$.message").value("El proveedor de IA no respondió bien."))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("test-secret-key");
    }

    @Test
    void si_todos_los_modelos_responden_sin_texto_responde_502() throws Exception {
        server.expect(requestTo(MODEL_A_URL))
                .andRespond(withSuccess("""
                        {"candidates":[]}""", MediaType.APPLICATION_JSON));
        server.expect(requestTo(MODEL_B_URL))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[]}}]}""", MediaType.APPLICATION_JSON));

        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("El proveedor de IA no respondió bien."));
    }

    @Test
    void body_sin_prompt_responde_400_con_el_campo_que_fallo() throws Exception {
        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "   "}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(400))
                .andExpect(jsonPath("$.fields.prompt").value("El prompt es obligatorio"));
    }

    @Test
    void history_con_rol_invalido_responde_400_y_menciona_history() throws Exception {
        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo",
                                 "history": [{"role": "sistema", "text": "x"}]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(400))
                .andExpect(jsonPath("$.fields['history[0].role']")
                        .value("El rol debe ser user o assistant"));
    }

    @Test
    void sin_history_responde_200_igual_que_antes() throws Exception {
        server.expect(requestTo(MODEL_A_URL))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"hola"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("hola"))
                .andExpect(jsonPath("$.model").value("model-a"));
    }

    @Test
    void status_esta_disponible_cuando_hay_clave_y_modelos() throws Exception {
        mvc.perform(get("/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.provider").value("gemini"))
                .andExpect(jsonPath("$.models[0]").value("model-a"))
                .andExpect(jsonPath("$.models[1]").value("model-b"));
    }
}
