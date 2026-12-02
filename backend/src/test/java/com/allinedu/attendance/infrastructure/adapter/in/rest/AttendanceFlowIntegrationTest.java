package com.allinedu.attendance.infrastructure.adapter.in.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.school.SchoolTestData;
import com.jayway.jsonpath.JsonPath;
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
class AttendanceFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    long docente;
    long seccion;
    long seccionAjena;
    long ana;
    long beto;
    long carlos;
    String token;

    @BeforeAll
    void preparar() throws Exception {
        SchoolTestData datos = new SchoolTestData(jdbc);
        IdentityTestData identidades = new IdentityTestData(jdbc);
        docente = datos.cuenta("Rosa", "Quispe", "flujo.asistencia@test.allinedu");
        identidades.rol(docente, "DOCENTE");
        seccion = datos.seccion("A", "PRI-04");
        seccionAjena = datos.seccion("B", "PRI-04");
        datos.asignacion(docente, seccion);
        ana = datos.estudiante("Ana", "Torres", "ASIS-FLUJO-001", seccion);
        beto = datos.estudiante("Beto", "Quispe", "ASIS-FLUJO-002", seccion);
        carlos = datos.estudiante("Carlos", "Rojas", "ASIS-FLUJO-003", seccionAjena);
        token = login("flujo.asistencia@test.allinedu", SchoolTestData.CLAVE);
    }

    @Test
    void guardar_y_consultar_la_asistencia_devuelve_el_json_de_la_web() throws Exception {
        mvc.perform(post("/api/v1/sections/{sectionId}/attendance", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-14", "attendance": [
                                    {"studentId": %d, "status": "PRESENTE"},
                                    {"studentId": %d, "present": false}
                                ]}""".formatted(ana, beto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].studentId").value(beto))
                .andExpect(jsonPath("$[0].studentName").value("Beto Quispe"))
                .andExpect(jsonPath("$[0].date").value("2026-09-14"))
                .andExpect(jsonPath("$[0].present").value(false))
                .andExpect(jsonPath("$[0].status").value("AUSENTE"))
                .andExpect(jsonPath("$[1].studentId").value(ana))
                .andExpect(jsonPath("$[1].studentName").value("Ana Torres"))
                .andExpect(jsonPath("$[1].present").value(true))
                .andExpect(jsonPath("$[1].status").value("PRESENTE"));

        mvc.perform(get("/api/v1/sections/{sectionId}/attendance", seccion)
                        .param("date", "2026-09-14")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].studentName").value("Beto Quispe"))
                .andExpect(jsonPath("$[0].present").value(false))
                .andExpect(jsonPath("$[0].status").value("AUSENTE"))
                .andExpect(jsonPath("$[1].studentName").value("Ana Torres"))
                .andExpect(jsonPath("$[1].present").value(true))
                .andExpect(jsonPath("$[1].status").value("PRESENTE"));
    }

    @Test
    void corregir_la_misma_fecha_reemplaza_los_registros() throws Exception {
        mvc.perform(post("/api/v1/sections/{sectionId}/attendance", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-15", "attendance": [
                                    {"studentId": %d, "status": "PRESENTE"},
                                    {"studentId": %d, "status": "AUSENTE"}
                                ]}""".formatted(ana, beto)))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/sections/{sectionId}/attendance", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-15", "attendance": [
                                    {"studentId": %d, "status": "TARDANZA"}
                                ]}""".formatted(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(ana))
                .andExpect(jsonPath("$[0].status").value("TARDANZA"))
                .andExpect(jsonPath("$[0].present").value(true));

        mvc.perform(get("/api/v1/sections/{sectionId}/attendance", seccion)
                        .param("date", "2026-09-15")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("TARDANZA"));
    }

    @Test
    void una_seccion_ajena_responde_404_con_el_mensaje_de_la_web() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/attendance", seccionAjena)
                        .param("date", "2026-09-16")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Sección no encontrada o no asignada"));
    }

    @Test
    void un_alumno_no_matriculado_responde_404() throws Exception {
        mvc.perform(post("/api/v1/sections/{sectionId}/attendance", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-17", "attendance": [
                                    {"studentId": %d, "status": "PRESENTE"}
                                ]}""".formatted(carlos)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("El alumno no está matriculado en esta sección"));
    }

    @Test
    void un_status_invalido_responde_400() throws Exception {
        mvc.perform(post("/api/v1/sections/{sectionId}/attendance", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-18", "attendance": [
                                    {"studentId": %d, "status": "OTRO"}
                                ]}""".formatted(ana)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos inválidos"));
    }

    @Test
    void una_entrada_sin_status_ni_present_responde_400() throws Exception {
        mvc.perform(post("/api/v1/sections/{sectionId}/attendance", seccion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-09-19", "attendance": [
                                    {"studentId": %d}
                                ]}""".formatted(ana)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos inválidos"));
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
