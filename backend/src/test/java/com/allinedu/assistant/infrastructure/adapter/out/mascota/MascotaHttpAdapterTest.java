package com.allinedu.assistant.infrastructure.adapter.out.mascota;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

class MascotaHttpAdapterTest {

    private static final String BASE_URL = "https://mascota.test";

    private MockRestServiceServer server;
    private MascotaHttpAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        MascotaClient client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(MascotaClient.class);
        adapter = new MascotaHttpAdapter(client);
    }

    @Test
    void envia_el_contrato_y_devuelve_la_respuesta() {
        server.expect(requestTo(BASE_URL + "/v1/chat"))
                .andExpect(method(POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.conversationId").value("docente-42"))
                .andExpect(jsonPath("$.teacherName").value("Rosa"))
                .andExpect(jsonPath("$.screen").value("una clase del día, donde se marca si se logró"))
                .andExpect(jsonPath("$.message").value("Hola"))
                .andRespond(withSuccess("""
                        {"reply":"Hola, docente"}""", MediaType.APPLICATION_JSON));

        String reply = adapter.chat("docente-42", "Rosa",
                "una clase del día, donde se marca si se logró", "Hola");

        assertThat(reply).isEqualTo("Hola, docente");
        server.verify();
    }

    @Test
    void un_503_de_la_mascota_es_un_generador_no_disponible() {
        server.expect(requestTo(BASE_URL + "/v1/chat"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> adapter.chat("docente-42", "Rosa", "una clase", "Hola"))
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage(MascotaHttpAdapter.UNAVAILABLE);
        server.verify();
    }

    @Test
    void una_respuesta_sin_texto_es_un_generador_no_disponible() {
        server.expect(requestTo(BASE_URL + "/v1/chat"))
                .andRespond(withSuccess("""
                        {"reply":"   "}""", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> adapter.chat("docente-42", "Rosa", "una clase", "Hola"))
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage(MascotaHttpAdapter.UNAVAILABLE);
        server.verify();
    }
}
