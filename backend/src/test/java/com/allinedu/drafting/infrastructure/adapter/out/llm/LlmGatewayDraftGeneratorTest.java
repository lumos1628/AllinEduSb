package com.allinedu.drafting.infrastructure.adapter.out.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import tools.jackson.databind.json.JsonMapper;

class LlmGatewayDraftGeneratorTest {

    private static final DraftContext CONTEXT = new DraftContext("4.º de primaria", List.of("Matemática"),
            "Repartimos", null, null, "Fracciones", null, 90, List.of(), List.of(), List.of(), List.of(),
            "", List.of(), List.of(), List.of());

    private record Reply(int status, String body) {
    }

    private HttpServer server;
    private final AtomicReference<Reply> generateReply = new AtomicReference<>();
    private final AtomicReference<Reply> statusReply = new AtomicReference<>();
    private SimpleMeterRegistry meters;
    private LlmGatewayDraftGenerator generator;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v1/generate", exchange -> respond(exchange, generateReply.get()));
        server.createContext("/v1/status", exchange -> respond(exchange, statusReply.get()));
        server.start();

        statusReply.set(new Reply(200, """
                {"available":true,"provider":"gemini","models":["gemini-falso"]}"""));
        generateReply.set(new Reply(200, JsonMapper.builder().build().writeValueAsString(java.util.Map.of(
                "text", draftJson(), "model", "gemini-falso", "attempts", 1, "durationMs", 12))));

        RestClient client = RestClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .build();
        LlmGatewayClient gateway = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(client))
                .build()
                .createClient(LlmGatewayClient.class);
        meters = new SimpleMeterRegistry();
        generator = new LlmGatewayDraftGenerator(gateway, meters);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void un_200_produce_el_borrador_parseado_y_marca_el_timer_ok() {
        GeneratedDraft draft = generator.generate(CONTEXT);

        assertThat(draft.model()).isEqualTo("gemini-falso");
        assertThat(draft.promptVersion()).isEqualTo(TelarPrompt.PROMPT_VERSION);
        assertThat(draft.activities()).hasSize(2);
        assertThat(draft.totalMinutes()).isEqualTo(90);
        assertThat(meters.get(LlmGatewayDraftGenerator.TIMER)
                .tag("resultado", "ok").timer().count()).isEqualTo(1);
    }

    @Test
    void un_503_del_gateway_es_un_generador_ocupado_y_marca_error() {
        generateReply.set(new Reply(503, """
                {"error":503,"message":"El generador está ocupado. Intenta de nuevo en un minuto."}"""));

        assertThatThrownBy(() -> generator.generate(CONTEXT))
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage(LlmGatewayDraftGenerator.BUSY);
        assertThat(meters.get(LlmGatewayDraftGenerator.TIMER)
                .tag("resultado", "error").timer().count()).isEqualTo(1);
    }

    @Test
    void un_502_del_gateway_es_un_generador_ocupado_y_marca_error() {
        generateReply.set(new Reply(502, """
                {"error":502,"message":"El proveedor de IA no respondió bien."}"""));

        assertThatThrownBy(() -> generator.generate(CONTEXT))
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage(LlmGatewayDraftGenerator.BUSY);
        assertThat(meters.get(LlmGatewayDraftGenerator.TIMER)
                .tag("resultado", "error").timer().count()).isEqualTo(1);
    }

    @Test
    void un_400_del_gateway_es_un_error_del_core_y_la_docente_ve_ocupado_no_configurada() {
        generateReply.set(new Reply(400, """
                {"error":400,"message":"Datos inválidos","fields":{"prompt":"máximo 60000 caracteres"}}"""));

        assertThatThrownBy(() -> generator.generate(CONTEXT))
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage(LlmGatewayDraftGenerator.BUSY);
        assertThat(meters.get(LlmGatewayDraftGenerator.TIMER)
                .tag("resultado", "error").timer().count()).isEqualTo(1);
    }

    @Test
    void available_false_es_generacion_no_configurada() {
        statusReply.set(new Reply(200, """
                {"available":false,"provider":"gemini","models":[]}"""));

        assertThatThrownBy(generator::isAvailable)
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(LlmGatewayDraftGenerator.NOT_CONFIGURED);
    }

    @Test
    void el_gateway_caido_es_un_generador_ocupado() {
        server.stop(0);

        assertThatThrownBy(generator::isAvailable)
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage(LlmGatewayDraftGenerator.BUSY);
    }

    @Test
    void un_borrador_sin_actividades_marca_el_timer_incompleto() {
        generateReply.set(new Reply(200, JsonMapper.builder().build().writeValueAsString(java.util.Map.of(
                "text", "{}", "model", "gemini-falso", "attempts", 1, "durationMs", 5))));

        GeneratedDraft draft = generator.generate(CONTEXT);

        assertThat(draft.isUsable()).isFalse();
        assertThat(meters.get(LlmGatewayDraftGenerator.TIMER)
                .tag("resultado", "incompleto").timer().count()).isEqualTo(1);
    }

    private static String draftJson() {
        return """
                {"evidencia":"Ficha",
                 "actividades":[
                   {"momento":"INICIO","titulo":"Propósito","instrucciones":"Se comunican los criterios.","minutos":15,"paso":0},
                   {"momento":"DESARROLLO","titulo":"Reparto","instrucciones":"Reparten en grupos.","minutos":75,"paso":1}],
                 "dua":{"representacion":"Con tiras.","accion_expresion":"Oral.","compromiso":"En parejas."},
                 "materiales":[],"supuestos":[]}""";
    }

    private static void respond(HttpExchange exchange, Reply reply) throws IOException {
        byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(reply.status(), body.length);
        try (var output = exchange.getResponseBody()) {
            output.write(body);
        }
    }
}
