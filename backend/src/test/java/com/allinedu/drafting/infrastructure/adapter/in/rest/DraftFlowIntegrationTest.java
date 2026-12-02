package com.allinedu.drafting.infrastructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.port.out.SessionDraftGeneratorPort;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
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
@Import({TestcontainersConfig.class, DraftFlowIntegrationTest.FakeGeneratorConfig.class})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DraftFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    Fixture generar;
    Fixture nudos;
    Fixture conTexto;
    Fixture classroom;
    Fixture remember;
    Fixture lote;
    String tokenSinRol;

    @BeforeAll
    void preparar() throws Exception {
        SchoolTestData school = new SchoolTestData(jdbc);
        PlanningTestData planning = new PlanningTestData(jdbc, school);
        IdentityTestData identities = new IdentityTestData(jdbc);

        generar = fixture(planning, identities, "generar");
        nudos = fixture(planning, identities, "nudos");
        conTexto = fixture(planning, identities, "texto");
        classroom = fixture(planning, identities, "aula");
        remember = fixture(planning, identities, "recordar");

        long docenteLote = planning.cuenta("Lote", "Docente", "lote.drafting@test.allinedu");
        identities.rol(docenteLote, "DOCENTE");
        long seccionLote = planning.seccion("A lote", "PRI-04");
        planning.asignacion(docenteLote, seccionLote);
        long planLote = planning.planificacion(seccionLote, docenteLote, "Plan lote");
        long unidadLote = planning.unidad(planLote, "Unidad lote", "Situación", "Propósito", "¿Pregunta?",
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        planning.destino(planLote, seccionLote);
        planning.competencia(unidadLote, "MAT_CANTIDAD", "Dar vuelto", "Calcula el vuelto");
        long sesionLote1 = planning.sesion(unidadLote, 1, "Lote 1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        long sesionLote2 = planning.sesion(unidadLote, 2, "Lote 2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        lote = new Fixture(login("lote.drafting@test.allinedu"), unidadLote, List.of(sesionLote1, sesionLote2));

        long secretaria = planning.cuenta("Secre", "Taria", "sinrol.drafting@test.allinedu");
        identities.rol(secretaria, "SECRETARIA");
        tokenSinRol = login("sinrol.drafting@test.allinedu");

        long actividad = planning.actividad(conTexto.sessions.get(0), 1, "INICIO", "Propio",
                "Texto escrito por la docente", 90);
        planning.origenActividad(actividad, "DOCENTE");
    }

    @Test
    void generar_deja_actividades_generadas_sin_aprobar_y_con_nudos() throws Exception {
        mvc.perform(post("/api/v1/sessions/{id}/draft", generar.sessions.get(0))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + generar.token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(generar.sessions.get(0)))
                .andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.generated").value(true))
                .andExpect(jsonPath("$.regenerable").value(true))
                .andExpect(jsonPath("$.activities[0].generated").value(true))
                .andExpect(jsonPath("$.activities[0].moment").value("INICIO"))
                .andExpect(jsonPath("$.knots[0].type").value("SUPUESTO"))
                .andExpect(jsonPath("$.knots[0].id").isNumber());
    }

    @Test
    void responder_un_nudo_actualiza_el_estado_y_un_nudo_viejo_responde_404() throws Exception {
        String first = mvc.perform(post("/api/v1/sessions/{id}/draft", nudos.sessions.get(0))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nudos.token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long oldKnot = ((Number) JsonPath.read(first, "$.knots[0].id")).longValue();

        String second = mvc.perform(post("/api/v1/sessions/{id}/draft", nudos.sessions.get(0))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nudos.token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long currentKnot = ((Number) JsonPath.read(second, "$.knots[0].id")).longValue();

        mvc.perform(put("/api/v1/sessions/{id}/knots/{knot}", nudos.sessions.get(0), oldKnot)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nudos.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answer":"ACEPTADO","remember":false}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Esa pregunta ya no está vigente: el borrador cambió."));

        mvc.perform(put("/api/v1/sessions/{id}/knots/{knot}", nudos.sessions.get(0), currentKnot)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nudos.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answer":"ACEPTADO","remember":false}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.knots[0].state").value("ACEPTADO"));
    }

    @Test
    void una_sesion_con_texto_de_la_docente_no_se_genera() throws Exception {
        mvc.perform(post("/api/v1/sessions/{id}/draft", conTexto.sessions.get(0))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + conTexto.token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya escribiste parte de esta sesión. Para no perder "
                        + "lo tuyo, cámbiala desde «Editar la sesión»."));
    }

    @Test
    void mi_aula_se_lee_se_guarda_y_respeta_el_limite() throws Exception {
        mvc.perform(get("/api/v1/me/classroom")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + classroom.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value(""));

        mvc.perform(put("/api/v1/me/classroom")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + classroom.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "  Los domingos hay una feria en la losa deportiva.  "}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Los domingos hay una feria en la losa deportiva."));

        mvc.perform(get("/api/v1/me/classroom")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + classroom.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Los domingos hay una feria en la losa deportiva."));

        mvc.perform(put("/api/v1/me/classroom")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + classroom.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "%s"}""".formatted("x".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("«Mi aula» admite hasta 2000 caracteres."));
    }

    @Test
    void recordar_un_cambio_lo_agrega_a_mi_aula() throws Exception {
        String body = mvc.perform(post("/api/v1/sessions/{id}/draft", remember.sessions.get(0))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + remember.token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long knot = ((Number) JsonPath.read(body, "$.knots[0].id")).longValue();

        mvc.perform(put("/api/v1/sessions/{id}/knots/{knot}", remember.sessions.get(0), knot)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + remember.token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answer":"CAMBIO","text":"Los domingos hay feria.","remember":true}"""))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/me/classroom")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + remember.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Los domingos hay feria."));
    }

    @Test
    void prepara_la_unidad_en_lote_y_el_estado_termina() throws Exception {
        mvc.perform(post("/api/v1/units/{id}/drafts", lote.unit)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + lote.token))
                .andExpect(status().isOk());

        long deadline = System.currentTimeMillis() + 5000;
        boolean finished = false;
        String last = "";
        while (System.currentTimeMillis() < deadline) {
            last = mvc.perform(get("/api/v1/units/{id}/drafts", lote.unit)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + lote.token))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            if (!Boolean.TRUE.equals(JsonPath.read(last, "$.running"))) {
                finished = true;
                break;
            }
            Thread.sleep(50);
        }

        assertThat(finished).as("la preparación en lote debe terminar").isTrue();
        assertThat((Integer) JsonPath.read(last, "$.total")).isEqualTo(2);
        assertThat((Integer) JsonPath.read(last, "$.done")).isEqualTo(2);
        assertThat((Integer) JsonPath.read(last, "$.failed")).isZero();
        assertThat((Integer) JsonPath.read(last, "$.pending")).isZero();
        assertThat(jdbc.queryForObject("""
                select count(distinct sesion_id) from actividades_sesion
                where sesion_id in (?, ?)""", Long.class,
                lote.sessions.get(0), lote.sessions.get(1))).isEqualTo(2);
    }

    @Test
    void sin_rol_docente_no_puede_gastar_cuota_de_ia() throws Exception {
        mvc.perform(post("/api/v1/sessions/{id}/draft", generar.sessions.get(0))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenSinRol))
                .andExpect(status().isForbidden());
    }

    private Fixture fixture(PlanningTestData planning, IdentityTestData identities, String suffix) throws Exception {
        String email = suffix + ".drafting@test.allinedu";
        long docente = planning.cuenta("Docente", suffix, email);
        identities.rol(docente, "DOCENTE");
        long seccion = planning.seccion("A " + suffix, "PRI-04");
        planning.asignacion(docente, seccion);
        long planificacion = planning.planificacion(seccion, docente, "Plan " + suffix);
        long unidad = planning.unidad(planificacion, "Unidad " + suffix, "Situación", "Propósito", "¿Pregunta?",
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", "Dar vuelto", "Calcula el vuelto");
        long sesion = planning.sesion(unidad, 1, "Sesión " + suffix, "Propósito", "BORRADOR",
                List.of("MAT_CANTIDAD"));
        return new Fixture(login(email), unidad, List.of(sesion));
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

    private record Fixture(String token, long unit, List<Long> sessions) {
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeGeneratorConfig {

        @Bean
        @Primary
        SessionDraftGeneratorPort fakeGenerator() {
            return new SessionDraftGeneratorPort() {
                @Override
                public boolean isAvailable() {
                    return true;
                }

                @Override
                public GeneratedDraft generate(DraftContext context) {
                    int start = 10;
                    int end = 10;
                    int steps = context.didacticSteps().size();
                    int development = Math.max(steps > 0 ? steps : 1, context.durationMinutes() - start - end);
                    int perStep = development / Math.max(1, steps);
                    int extra = steps > 0 ? development % steps : 0;

                    List<GeneratedDraft.Activity> activities = new ArrayList<>();
                    activities.add(new GeneratedDraft.Activity("INICIO", "Inicio",
                            "Se comunican el propósito y los criterios de evaluación.", start, null));
                    if (steps == 0) {
                        activities.add(new GeneratedDraft.Activity("DESARROLLO", "Desarrollo",
                                "Trabajan en grupos.", development, null));
                    } else {
                        for (int i = 0; i < steps; i++) {
                            activities.add(new GeneratedDraft.Activity("DESARROLLO",
                                    context.didacticSteps().get(i).name(), "Trabajan en grupos.",
                                    perStep + (i == 0 ? extra : 0), i + 1));
                        }
                    }
                    activities.add(new GeneratedDraft.Activity("CIERRE", "Cierre",
                            "Comentan qué aprendieron.", end, null));

                    return new GeneratedDraft("Ficha resuelta por los estudiantes.", activities,
                            List.of(new GeneratedDraft.Dua("REPRESENTACION", "Con tiras."),
                                    new GeneratedDraft.Dua("ACCION_EXPRESION", "Oral o escrito."),
                                    new GeneratedDraft.Dua("COMPROMISO", "En parejas.")),
                            List.of(new GeneratedDraft.Material("Tiras de papel", 1, false)),
                            List.of(new GeneratedDraft.Assumption("Hay una feria cerca de la escuela", null)),
                            "gemini-falso", "telar-6");
                }
            };
        }
    }
}
