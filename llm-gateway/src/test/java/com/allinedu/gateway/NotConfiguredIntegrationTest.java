package com.allinedu.gateway;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "llm.gemini.api-key=",
        "llm.gemini.models=model-a"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotConfiguredIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void sin_api_key_generar_responde_503_de_no_configurada() throws Exception {
        mvc.perform(post("/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prompt": "Escribe un saludo"}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value(503))
                .andExpect(jsonPath("$.message").value(
                        "La generación no está configurada en el servidor."));
    }

    @Test
    void status_avisa_que_no_esta_disponible() throws Exception {
        mvc.perform(get("/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.provider").value("gemini"))
                .andExpect(jsonPath("$.models[0]").value("model-a"));
    }

    @Test
    void el_health_del_componente_gemini_queda_out_of_service_sin_llamar_al_proveedor() throws Exception {
        mvc.perform(get("/actuator/health/gemini"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("OUT_OF_SERVICE"))
                .andExpect(jsonPath("$.details.provider").value("gemini"));
    }
}
