package com.allinedu.gateway.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class GeminiProviderTest {

    private static final String BASE_URL = "https://gemini.test/v1beta";
    private static final String MODEL = "gemini-prueba";

    private GeminiProvider provider;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        GeminiProperties properties = new GeminiProperties(
                BASE_URL,
                "clave-segura",
                List.of(MODEL),
                Duration.ofSeconds(5),
                Duration.ofSeconds(60),
                2,
                3000,
                2,
                4);
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        provider = new GeminiProvider(properties, builder.baseUrl(BASE_URL).build());
    }

    @Test
    void arma_systemInstruction_contents_y_generationConfig_con_schema_y_manda_la_clave_en_la_cabecera() {
        JsonNode schema = JsonMapper.builder().build().readTree("""
                {"type":"OBJECT","properties":{"texto":{"type":"STRING"}}}""");

        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andExpect(method(POST))
                .andExpect(header("x-goog-api-key", "clave-segura"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value("Sé breve"))
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Escribe un saludo"))
                .andExpect(jsonPath("$.generationConfig.temperature").value(0.3))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseSchema.type").value("OBJECT"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"hola"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        LlmResult result = provider.generate(
                MODEL, new LlmRequest("Sé breve", "Escribe un saludo", 0.3, schema, List.of()));

        assertThat(result.text()).isEqualTo("hola");
        server.verify();
    }

    @Test
    void traduce_el_historial_en_orden_con_los_roles_de_gemini() {
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Hola"))
                .andExpect(jsonPath("$.contents[1].role").value("model"))
                .andExpect(jsonPath("$.contents[1].parts[0].text").value("¿En qué te ayudo?"))
                .andExpect(jsonPath("$.contents[2].role").value("user"))
                .andExpect(jsonPath("$.contents[2].parts[0].text").value("Explícame la sesión"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"claro"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        List<LlmTurn> history = List.of(
                new LlmTurn(LlmTurn.Role.USER, "Hola"),
                new LlmTurn(LlmTurn.Role.ASSISTANT, "¿En qué te ayudo?"));

        provider.generate(MODEL, new LlmRequest(null, "Explícame la sesión", 0.7, null, history));

        server.verify();
    }

    @Test
    void sin_esquema_no_pide_json() {
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andExpect(jsonPath("$.generationConfig.temperature").value(0.7))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").doesNotExist())
                .andExpect(jsonPath("$.generationConfig.responseSchema").doesNotExist())
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"texto libre"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        LlmResult result = provider.generate(MODEL, new LlmRequest(null, "Hola", 0.7, null, List.of()));

        assertThat(result.text()).isEqualTo("texto libre");
        server.verify();
    }

    @Test
    void omite_systemInstruction_y_responseSchema_cuando_no_vienen() {
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andExpect(jsonPath("$.systemInstruction").doesNotExist())
                .andExpect(jsonPath("$.generationConfig.responseSchema").doesNotExist())
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"ok"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        provider.generate(MODEL, new LlmRequest(null, "Hola", 0.5, null, List.of()));

        server.verify();
    }

    @Test
    void extrae_el_texto_del_ultimo_part_del_primer_candidate() {
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[
                          {"text":"ignorado"},{"text":"el último"}]}}]}""",
                        MediaType.APPLICATION_JSON));

        LlmResult result = provider.generate(MODEL, new LlmRequest(null, "Hola", 0.5, null, List.of()));

        assertThat(result.text()).isEqualTo("el último");
        server.verify();
    }

    @Test
    void respuesta_sin_candidates_es_un_error_de_proveedor() {
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() ->
                        provider.generate(MODEL, new LlmRequest(null, "Hola", 0.5, null, List.of())))
                .isInstanceOf(ProviderBadResponseException.class)
                .hasMessageContaining("candidates");
        server.verify();
    }

    @Test
    void texto_vacio_es_un_error_de_proveedor() {
        server.expect(requestTo(BASE_URL + "/models/" + MODEL + ":generateContent"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"   "}]}}]}""",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() ->
                        provider.generate(MODEL, new LlmRequest(null, "Hola", 0.5, null, List.of())))
                .isInstanceOf(ProviderBadResponseException.class)
                .hasMessageContaining("vacío");
        server.verify();
    }
}
