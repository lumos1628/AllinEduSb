package com.allinedu.closure.infrastructure.adapter.in.rest;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.closure.ClosureTestData;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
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
class ClosureFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    long seccion;
    long seccionSinPeriodo;
    long periodo;
    long matriculaAna;
    long matriculaLuis;
    long matriculaMarta;
    long matriculaPedro;
    long competenciaMat;
    long competenciaCom;
    String tokenDocente;
    String tokenSecretaria;

    @BeforeAll
    void preparar() throws Exception {
        SchoolTestData school = new SchoolTestData(jdbc);
        PlanningTestData planning = new PlanningTestData(jdbc, school);
        ClosureTestData datos = new ClosureTestData(jdbc);
        IdentityTestData identidades = new IdentityTestData(jdbc);

        long docente = planning.cuenta("Rosa", "Quispe", "flujo.closure@test.allinedu");
        identidades.rol(docente, "DOCENTE");
        long secretaria = planning.cuenta("Secre", "Taria", "flujo.closure.secretaria@test.allinedu");
        identidades.rol(secretaria, "SECRETARIA");

        seccion = planning.seccion("A", "PRI-04");
        long seccionAjena = planning.seccion("B", "PRI-04");
        planning.asignacion(docente, seccion);
        jdbc.update("""
                insert into asignaciones_docentes (cuenta_usuario_id, seccion_id, es_tutor)
                values (?, ?, false)
                """, secretaria, seccion);

        long periodoAnterior = datos.periodo(seccion, 1, "CERRADO", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 5, 31));
        periodo = datos.periodo(seccion, 2, "ABIERTO", LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 8, 31));

        competenciaMat = datos.competencia("MAT_CANTIDAD");
        competenciaCom = datos.competencia("COM_ESCRIBE");
        long planificacion = planning.planificacion(seccion, docente, "Plan 2026");
        long unidad = planning.unidad(planificacion, "Unidad", null, null, null,
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", null, null);
        planning.competencia(unidad, "COM_ESCRIBE", null, null);
        datos.vincularExperiencia(unidad, periodo);

        long ana = school.estudiante("Ana", "Apaza", "CLOSURE-FLOW-001", seccion);
        long luis = school.estudiante("Luis", "Rojas", "CLOSURE-FLOW-002", seccion);
        long marta = school.estudiante("Marta", "Torres", "CLOSURE-FLOW-003", seccion);
        long pedro = school.estudiante("Pedro", "Vega", "CLOSURE-FLOW-004", seccionAjena);
        matriculaAna = datos.matricula(ana);
        matriculaLuis = datos.matricula(luis);
        matriculaMarta = datos.matricula(marta);
        matriculaPedro = datos.matricula(pedro);
        datos.progreso(matriculaAna, competenciaMat, periodoAnterior, "EVALUADA", "C", "Conclusión anterior", "Recomendación anterior");
        datos.progreso(matriculaAna, competenciaMat, periodo, "EVALUADA", "B", "Conclusión actual", "Recomendación actual");

        SchoolTestData schoolSinPeriodo = new SchoolTestData(jdbc);
        PlanningTestData planningSinPeriodo = new PlanningTestData(jdbc, schoolSinPeriodo);
        seccionSinPeriodo = planningSinPeriodo.seccion("A", "PRI-04");
        planningSinPeriodo.asignacion(docente, seccionSinPeriodo);

        tokenDocente = login("flujo.closure@test.allinedu", SchoolTestData.CLAVE);
        tokenSecretaria = login("flujo.closure.secretaria@test.allinedu", SchoolTestData.CLAVE);
    }

    @Test
    void el_cierre_responde_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/closure", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodId").value(periodo))
                .andExpect(jsonPath("$.periodName").value("Bimestre 2"))
                .andExpect(jsonPath("$.startDate").value("2026-06-01"))
                .andExpect(jsonPath("$.endDate").value("2026-08-31"))
                .andExpect(jsonPath("$.competencies.length()").value(2))
                .andExpect(jsonPath("$.competencies[0].name").value("Escribe diversos tipos de textos en su lengua materna"))
                .andExpect(jsonPath("$.competencies[1].name").value("Resuelve problemas de cantidad"))
                .andExpect(jsonPath("$.students.length()").value(3))
                .andExpect(jsonPath("$.students[0].enrollmentId").value(matriculaAna))
                .andExpect(jsonPath("$.students[0].name").value("Ana Apaza"))
                .andExpect(jsonPath("$.students[0].marks[0].competencyId").value(competenciaMat))
                .andExpect(jsonPath("$.students[0].marks[0].level").value("B"))
                .andExpect(jsonPath("$.students[0].marks[0].previousLevel").value("C"))
                .andExpect(jsonPath("$.students[0].marks[0].missingConclusion").value(false))
                .andExpect(jsonPath("$.pendingConclusions").value(0));
    }

    @Test
    void sin_bimestre_abierto_responde_404() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/closure", seccionSinPeriodo)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No hay un bimestre abierto para esta sección"));
    }

    @Test
    void put_a_sin_conclusion_responde_200() throws Exception {
        mvc.perform(put("/api/v1/sections/{sectionId}/closure/marks", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(markJson(matriculaLuis, "A", null, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students[1].enrollmentId").value(matriculaLuis))
                .andExpect(jsonPath("$.students[1].marks[0].level").value("A"))
                .andExpect(jsonPath("$.students[1].marks[0].missingConclusion").value(false));
    }

    @Test
    void put_b_sin_conclusion_responde_400() throws Exception {
        mvc.perform(put("/api/v1/sections/{sectionId}/closure/marks", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(markJson(matriculaMarta, "B", null, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Con nivel B escribe la conclusión descriptiva y la recomendación (RVM N.º 048-2024-MINEDU)."));
    }

    @Test
    void un_estudiante_de_otra_seccion_responde_404() throws Exception {
        mvc.perform(put("/api/v1/sections/{sectionId}/closure/marks", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenDocente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(markJson(matriculaPedro, "A", null, null)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("El estudiante no está en esta sección"));
    }

    @Test
    void la_secretaria_no_puede_registrar_notas() throws Exception {
        mvc.perform(put("/api/v1/sections/{sectionId}/closure/marks", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenSecretaria)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(markJson(matriculaLuis, "A", null, null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void sin_token_responde_401() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/closure", seccion))
                .andExpect(status().isUnauthorized());
    }

    private String markJson(long enrollmentId, String level, String conclusion, String recommendation) {
        return """
                {"enrollmentId": %d, "competencyId": %d, "level": "%s",
                 "conclusion": %s, "recommendation": %s}""".formatted(enrollmentId, competenciaMat, level,
                conclusion == null ? "null" : "\"" + conclusion + "\"",
                recommendation == null ? "null" : "\"" + recommendation + "\"");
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
