package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.allinedu.scheduling.SchedulingTestData;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SchedulingFlowIntegrationTest {

    private static final LocalDate MONDAY = LocalDate.of(2099, 3, 2);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    long unidad;
    long sesion1;
    long sesion2;
    long seccion;
    long seccionAjena;
    long bloque;
    long bloqueAjena;
    String token;

    SchoolTestData school;
    PlanningTestData planning;
    SchedulingTestData datos;
    long docente;

    @BeforeAll
    void preparar() throws Exception {
        school = new SchoolTestData(jdbc);
        planning = new PlanningTestData(jdbc, school);
        datos = new SchedulingTestData(jdbc, school, planning);
        IdentityTestData identidades = new IdentityTestData(jdbc);

        docente = planning.cuenta("Rosa", "Quispe", "flujo.scheduling@test.allinedu");
        identidades.rol(docente, "DOCENTE");
        seccion = planning.seccion("A", "PRI-04");
        seccionAjena = planning.seccion("B", "PRI-04");
        planning.asignacion(docente, seccion);

        long planificacion = planning.planificacion(seccion, docente, "Plan 2099");
        unidad = planning.unidad(planificacion, "Unidad de prueba", "Situación", "Propósito",
                "¿Pregunta?", MONDAY, MONDAY.plusDays(14));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", "Propósito", "Evidencia");
        sesion1 = planning.sesion(unidad, 1, "S1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        sesion2 = planning.sesion(unidad, 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));

        long ofertaMat = datos.oferta(seccion, "MAT");
        datos.asignacionArea(ofertaMat, docente);
        bloque = datos.bloque(seccion, ofertaMat, 1, LocalTime.of(8, 0), LocalTime.of(9, 30));

        long ofertaAjena = datos.oferta(seccionAjena, "COM");
        bloqueAjena = datos.bloque(seccionAjena, ofertaAjena, 1, LocalTime.of(8, 0), LocalTime.of(9, 30));

        token = login("flujo.scheduling@test.allinedu", SchoolTestData.CLAVE);
    }

    @Test
    void la_semana_responde_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/week", seccion)
                        .param("date", MONDAY.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sectionId").value(seccion))
                .andExpect(jsonPath("$.weekStart").value("2099-03-02"))
                .andExpect(jsonPath("$.today").value("2099-03-02"))
                .andExpect(jsonPath("$.blocks[0].slotId").value(bloque))
                .andExpect(jsonPath("$.blocks[0].dayOfWeek").value(1))
                .andExpect(jsonPath("$.blocks[0].date").value("2099-03-02"))
                .andExpect(jsonPath("$.blocks[0].start").value("8:00"))
                .andExpect(jsonPath("$.blocks[0].end").value("9:30"))
                .andExpect(jsonPath("$.blocks[0].area").value("Matemática"))
                .andExpect(jsonPath("$.blocks[0].mine").value(true))
                .andExpect(jsonPath("$.blocks[0].session").value(nullValue()))
                .andExpect(jsonPath("$.blocks[0].suggestion.sessionId").value(sesion1))
                .andExpect(jsonPath("$.blocks[0].suggestion.number").value(1))
                .andExpect(jsonPath("$.blocks[0].suggestion.total").value(3))
                .andExpect(jsonPath("$.blocks[0].suggestion.title").value("S1"))
                .andExpect(jsonPath("$.unit.id").value(unidad))
                .andExpect(jsonPath("$.unit.number").value(1))
                .andExpect(jsonPath("$.unit.title").value("Unidad de prueba"))
                .andExpect(jsonPath("$.unit.approvedSessions").value(0))
                .andExpect(jsonPath("$.unit.totalSessions").value(2));
    }

    @Test
    void las_opciones_de_la_clase_responden_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/slots/{slotId}", seccion, bloque)
                        .param("date", MONDAY.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotId").value(bloque))
                .andExpect(jsonPath("$.date").value("2099-03-02"))
                .andExpect(jsonPath("$.area").value("Matemática"))
                .andExpect(jsonPath("$.start").value("8:00"))
                .andExpect(jsonPath("$.end").value("9:30"))
                .andExpect(jsonPath("$.unitId").value(unidad))
                .andExpect(jsonPath("$.unitTitle").value("Unidad de prueba"))
                .andExpect(jsonPath("$.existingSessionId").value(nullValue()))
                .andExpect(jsonPath("$.candidates[0].id").value(sesion1))
                .andExpect(jsonPath("$.candidates[0].number").value(1))
                .andExpect(jsonPath("$.candidates[0].title").value("S1"))
                .andExpect(jsonPath("$.candidates[0].approved").value(false))
                .andExpect(jsonPath("$.candidates[0].competencies[0]").value("Resuelve problemas de cantidad"))
                .andExpect(jsonPath("$.candidates[0].activities").value(0))
                .andExpect(jsonPath("$.candidates[0].openKnots").value(0))
                .andExpect(jsonPath("$.candidates[1].id").value(sesion2))
                .andExpect(jsonPath("$.overdue").value(0))
                .andExpect(jsonPath("$.turn").value(0));
    }

    @Test
    void una_seccion_ajena_responde_404() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/week", seccionAjena)
                        .param("date", MONDAY.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Sección no encontrada o no asignada"));
    }

    @Test
    void un_bloque_de_otra_seccion_responde_404() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/slots/{slotId}", seccion, bloqueAjena)
                        .param("date", MONDAY.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Bloque del horario no encontrado"));
    }

    @Test
    void una_fecha_que_no_corresponde_responde_400() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/slots/{slotId}", seccion, bloque)
                        .param("date", TUESDAY.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ese bloque no se dicta en la fecha indicada."));
    }

    @Test
    void preparar_con_sesion_existente_devuelve_la_misma_sesion() throws Exception {
        var e = escenario(LocalDate.of(2099, 3, 2), 1, LocalDate.of(2099, 3, 2), true);

        String posted = mvc.perform(post("/api/v1/sections/{sectionId}/slots/{slotId}/session", e.seccion(), e.bloque())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-03-02"}"""))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long sessionId = ((Number) JsonPath.read(posted, "$.id")).longValue();
        String fetched = mvc.perform(get("/api/v1/sessions/{sessionId}", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(posted).isEqualTo(fetched);
        assertThat(sessionId).isEqualTo(e.sesion());
    }

    @Test
    void preparar_creando_una_sesion_nueva_devuelve_el_mismo_json_que_get() throws Exception {
        var e = escenario(LocalDate.of(2099, 3, 2), 1, LocalDate.of(2099, 3, 2), false);

        String posted = mvc.perform(post("/api/v1/sections/{sectionId}/slots/{slotId}/session", e.seccion(), e.bloque())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-03-02"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Matemática del lunes 2"))
                .andReturn().getResponse().getContentAsString();
        long sessionId = ((Number) JsonPath.read(posted, "$.id")).longValue();
        String fetched = mvc.perform(get("/api/v1/sessions/{sessionId}", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(posted).isEqualTo(fetched);
    }

    @Test
    void logrado_y_deshacer() throws Exception {
        var e = escenario(LocalDate.of(2026, 9, 14), 1, LocalDate.of(2026, 9, 14), true);

        mvc.perform(post("/api/v1/sections/{sectionId}/slots/{slotId}/achieved", e.seccion(), e.bloque())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-14"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("LOGRADA"));

        mvc.perform(delete("/api/v1/sections/{sectionId}/slots/{slotId}/achieved", e.seccion(), e.bloque())
                        .param("date", "2026-09-14")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value(nullValue()));
    }

    @Test
    void proponer_reacomodo_no_cambia_ninguna_fecha() throws Exception {
        var e = escenario(LocalDate.of(2026, 9, 14), 1, LocalDate.of(2026, 9, 14), true);
        datos.bloque(e.seccion(), e.oferta(), 4, LocalTime.of(8, 0), LocalTime.of(9, 30));
        long segunda = planning.sesion(e.unidad(), 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        datos.planificarSesion(segunda, e.bloque(), LocalDate.of(2026, 9, 21));

        mvc.perform(post("/api/v1/sections/{sectionId}/reschedules/proposal", e.seccion())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalJson(e, "NO_SE_LOGRO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").value(notNullValue()))
                .andExpect(jsonPath("$.items[0].from.slotId").value(e.bloque()))
                .andExpect(jsonPath("$.items[0].to.date").value("2026-09-17"));

        assertThat(fechaDe(e.sesion())).isEqualTo(LocalDate.of(2026, 9, 14));
        assertThat(fechaDe(segunda)).isEqualTo(LocalDate.of(2026, 9, 21));
        assertThat(jdbc.queryForObject("select count(*) from reacomodos", Long.class)).isZero();
    }

    @Test
    void aplicar_y_descartar() throws Exception {
        var e = escenario(LocalDate.of(2026, 9, 14), 1, LocalDate.of(2026, 9, 14), true);
        datos.bloque(e.seccion(), e.oferta(), 4, LocalTime.of(8, 0), LocalTime.of(9, 30));

        mvc.perform(post("/api/v1/sections/{sectionId}/reschedules", e.seccion())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(decisionJson(e, "NO_SE_LOGRO", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].outcome").value("SE_CORRE"));

        assertThat(fechaDe(e.sesion())).isEqualTo(LocalDate.of(2026, 9, 17));

        var d = escenario(LocalDate.of(2026, 9, 14), 1, LocalDate.of(2026, 9, 14), true);
        datos.bloque(d.seccion(), d.oferta(), 4, LocalTime.of(8, 0), LocalTime.of(9, 30));

        mvc.perform(post("/api/v1/sections/{sectionId}/reschedules", d.seccion())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(decisionJson(d, "NO_SE_LOGRO", false)))
                .andExpect(status().isOk());

        assertThat(fechaDe(d.sesion())).isEqualTo(LocalDate.of(2026, 9, 14));
        assertThat(jdbc.queryForObject(
                "select count(*) from reacomodos where decision = 'DESCARTADO'", Long.class)).isGreaterThan(0);
    }

    private Escenario escenario(LocalDate start, int diaSemana, LocalDate fecha, boolean planificar) {
        long seccionNueva = planning.seccion("A" + Long.toString(System.nanoTime()).substring(8), "PRI-04");
        planning.asignacion(docente, seccionNueva);
        long planificacion = planning.planificacion(seccionNueva, docente, "Plan " + System.nanoTime());
        long unidadNueva = planning.unidad(planificacion, "Unidad", null, null, null, start, start.plusDays(14));
        planning.destino(planificacion, seccionNueva);
        planning.competencia(unidadNueva, "MAT_CANTIDAD", "Propósito", "Evidencia");
        long oferta = datos.oferta(seccionNueva, "MAT");
        datos.asignacionArea(oferta, docente);
        long bloqueNuevo = datos.bloque(seccionNueva, oferta, diaSemana, LocalTime.of(8, 0), LocalTime.of(9, 30));
        long sesion = planning.sesion(unidadNueva, 1, "S1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        if (planificar) {
            datos.planificarSesion(sesion, bloqueNuevo, fecha);
        }
        return new Escenario(seccionNueva, unidadNueva, oferta, bloqueNuevo, sesion);
    }

    private LocalDate fechaDe(long sesion) {
        return jdbc.queryForObject("select fecha from sesiones_planificadas where id = ?", LocalDate.class, sesion);
    }

    private static String proposalJson(Escenario e, String reason) {
        return """
                {"slotId": %d, "date": "2026-09-14", "reason": "%s", "wholeDay": false, "activity": null,
                 "leaveOut": []}""".formatted(e.bloque(), reason);
    }

    private static String decisionJson(Escenario e, String reason, boolean apply) {
        return """
                {"proposal": %s, "apply": %s, "shownAt": null}""".formatted(proposalJson(e, reason), apply);
    }

    private record Escenario(long seccion, long unidad, long oferta, long bloque, long sesion) {
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}""".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
