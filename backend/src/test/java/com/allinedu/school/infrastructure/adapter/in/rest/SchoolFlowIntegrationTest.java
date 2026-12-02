package com.allinedu.school.infrastructure.adapter.in.rest;

import static org.hamcrest.Matchers.notNullValue;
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
class SchoolFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    long seccionA;
    long seccionB;
    long seccionAjena;
    String token;

    @BeforeAll
    void preparar() throws Exception {
        SchoolTestData datos = new SchoolTestData(jdbc);
        IdentityTestData identidades = new IdentityTestData(jdbc);
        long docente = datos.cuenta("Rosa", "Quispe", "flujo.school@test.allinedu");
        identidades.rol(docente, "DOCENTE");
        seccionA = datos.seccion("A", "PRI-04");
        seccionB = datos.seccion("B", "PRI-04");
        seccionAjena = datos.seccion("A", "PRI-05");
        datos.asignacion(docente, seccionA);
        datos.asignacion(docente, seccionB);
        datos.estudiante("Ana", "Torres", "FLUJO-001", seccionA);
        datos.estudiante("Beto", "Quispe", "FLUJO-002", seccionA);
        token = login("flujo.school@test.allinedu", SchoolTestData.CLAVE);
    }

    @Test
    void mis_secciones_responde_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/sections/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(seccionA))
                .andExpect(jsonPath("$[0].nombre").value("A"))
                .andExpect(jsonPath("$[0].grado").value("4.º de primaria"))
                .andExpect(jsonPath("$[0].descripcion").value("4.º de primaria - A"))
                .andExpect(jsonPath("$[1].id").value(seccionB));
    }

    @Test
    void estudiantes_de_una_seccion_asignada_llegan_ordenados_por_apellidos_y_nombres() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/students", seccionA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(notNullValue()))
                .andExpect(jsonPath("$[0].name").value("Beto Quispe"))
                .andExpect(jsonPath("$[0].code").value("FLUJO-002"))
                .andExpect(jsonPath("$[1].name").value("Ana Torres"))
                .andExpect(jsonPath("$[1].code").value("FLUJO-001"));
    }

    @Test
    void una_seccion_ajena_responde_404_con_el_mensaje_de_la_web() throws Exception {
        mvc.perform(get("/api/v1/sections/{sectionId}/students", seccionAjena)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Sección no encontrada o no asignada"));
    }

    @Test
    void sin_token_responde_401() throws Exception {
        mvc.perform(get("/api/v1/sections/me"))
                .andExpect(status().isUnauthorized());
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
