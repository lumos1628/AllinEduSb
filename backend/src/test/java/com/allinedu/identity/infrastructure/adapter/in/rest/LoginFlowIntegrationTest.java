package com.allinedu.identity.infrastructure.adapter.in.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.identity.IdentityTestData;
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

/**
 * El login de punta a punta, como lo usa la web: POST /api/v1/auth/login con el mismo JSON,
 * y después una ruta protegida con "Authorization: Bearer &lt;token&gt;".
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LoginFlowIntegrationTest {

    private static final String PROTEGIDA = "/actuator/metrics";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeAll
    void cuentas() {
        IdentityTestData datos = new IdentityTestData(jdbc);
        datos.rol(datos.cuenta("Rosa", "Quispe", "flujo.docente@test.allinedu", "clave-segura", "ACTIVA"), "DOCENTE");
        datos.rol(datos.cuenta("Revo", "Cada", "flujo.revocada@test.allinedu", "clave-segura", "REVOCADA"), "DOCENTE");
    }

    @Test
    void login_correcto_devuelve_el_contrato_que_espera_la_web_y_el_token_abre_las_rutas_protegidas() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "flujo.docente@test.allinedu", "password": "clave-segura"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(notNullValue()))
                .andExpect(jsonPath("$.userId").value(notNullValue()))
                .andExpect(jsonPath("$.name").value("Rosa Quispe"))
                .andExpect(jsonPath("$.email").value("flujo.docente@test.allinedu"))
                .andExpect(jsonPath("$.role").value("DOCENTE"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.token");

        mvc.perform(get(PROTEGIDA).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void clave_incorrecta_responde_401_con_el_mensaje_que_muestra_la_web() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "flujo.docente@test.allinedu", "password": "otra"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(401))
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
    }

    @Test
    void cuenta_revocada_no_entra() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "flujo.revocada@test.allinedu", "password": "clave-segura"}"""))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void datos_invalidos_responden_400_con_los_campos() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "no-es-correo", "password": ""}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos inválidos"))
                .andExpect(jsonPath("$.fields.email").value(notNullValue()))
                .andExpect(jsonPath("$.fields.password").value(notNullValue()));
    }

    @Test
    void sin_token_o_con_token_alterado_responde_401() throws Exception {
        mvc.perform(get(PROTEGIDA)).andExpect(status().isUnauthorized());
        mvc.perform(get(PROTEGIDA).header(HttpHeaders.AUTHORIZATION, "Bearer eyJhbGciOiJIUzI1NiJ9.e30.firma-falsa"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")));
    }

    @Test
    void las_rutas_publicas_no_piden_token() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
