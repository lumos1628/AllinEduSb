package com.allinedu.planning.infrastructure.adapter.in.rest;

import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.allinedu.TestcontainersConfig;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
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
class PlanningFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    long unidad;
    long unidadSesiones;
    long unidadAjena;
    long sesionDetalle;
    long sesionEdicion;
    long actividadEdicion;
    long sesionAprobacion;
    long sesionAjena;
    String token;

    @BeforeAll
    void preparar() throws Exception {
        SchoolTestData school = new SchoolTestData(jdbc);
        PlanningTestData datos = new PlanningTestData(jdbc, school);
        IdentityTestData identidades = new IdentityTestData(jdbc);

        long docente = datos.cuenta("Rosa", "Quispe", "flujo.planning@test.allinedu");
        identidades.rol(docente, "DOCENTE");
        long seccion = datos.seccion("A", "PRI-04");
        datos.asignacion(docente, seccion);
        datos.ugel(seccion, "UGEL Test");

        long planificacion = datos.planificacion(seccion, docente, "Plan 2026");
        unidad = datos.unidad(planificacion, "Unidad de prueba", "Situación significativa", "Propósito",
                "¿Cómo resolvemos?", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        datos.destino(planificacion, seccion);
        datos.competencia(unidad, "MAT_CANTIDAD", "Dar vuelto", "Calcula el vuelto");
        long sesion1 = datos.sesion(unidad, 1, "S1", "P1", "PUBLICADA", List.of("MAT_CANTIDAD"));
        long sesion2 = datos.sesion(unidad, 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        datos.actividad(sesion1, 1, "Actividad 1");
        datos.actividad(sesion1, 2, "Actividad 2");
        datos.actividad(sesion2, 1, "Actividad 3");
        datos.enfoque(unidad, "EA", "Respeto a toda forma de vida", "Reutilizan materiales");
        long criterio = datos.criterio(unidad, "MAT_CANTIDAD", "Suma precios en soles", 1);
        long instrumento = datos.instrumento(unidad, "Escala valorativa", "LISTA_COTEJO");
        long criterioInstrumento = datos.criterioInstrumento(instrumento, criterio, "Escala de criterios", 1);
        datos.nivelInstrumento(criterioInstrumento, "AD", "Logro destacado", 1);

        unidadSesiones = datos.unidad(planificacion, "Unidad de prueba", "Situación significativa", "Propósito",
                "¿Cómo resolvemos?", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15), 2);
        long criterioSesiones = datos.criterio(unidadSesiones, "MAT_CANTIDAD", "Suma precios en soles", 1);
        long instrumentoSesiones = datos.instrumento(unidadSesiones, "Escala valorativa", "LISTA_COTEJO");
        long criterioInstrumentoSesiones = datos.criterioInstrumento(instrumentoSesiones, criterioSesiones,
                "Escala de criterios", 1);
        datos.nivelInstrumento(criterioInstrumentoSesiones, "AD", "Logro destacado", 1);

        sesionDetalle = datos.sesion(unidadSesiones, 3, "Sesión detallada", "Propósito detallado", "BORRADOR",
                List.of("MAT_CANTIDAD"));
        datos.evidencia(sesionDetalle, "Calcula el vuelto", "ESCRITA");
        datos.dua(sesionDetalle, "REPRESENTACION", "Usar imágenes", "GENERADA");
        datos.enfoqueSesion(sesionDetalle, "EA", "Reutilizan materiales");
        datos.materialSesion(sesionDetalle, "Botellas", 2, "SUGERIDO", "GENERADA");
        datos.actividad(sesionDetalle, 1, "INICIO", "Saludo", "Saludo y asistencia", 5);
        long generacion1 = datos.generacion(sesionDetalle, docente, "gemini", "{}");
        datos.nudo(sesionDetalle, generacion1, "MINUTOS", "¿Cuánto dura?", "fragmento", "PENDIENTE", null);
        long generacion2 = datos.generacion(sesionDetalle, docente, "gemini", "{}");
        datos.nudo(sesionDetalle, generacion2, "PASOS", "¿Cuáles son los pasos?", null, "PENDIENTE", null);

        sesionEdicion = datos.sesion(unidadSesiones, 4, "Sesión editable", "Propósito", "BORRADOR",
                List.of("MAT_CANTIDAD"));
        actividadEdicion = datos.actividad(sesionEdicion, 1, "INICIO", "Inicio", "Instrucciones iniciales", 5);

        sesionAprobacion = datos.sesion(unidadSesiones, 5, "Sesión aprobable", "Propósito", "BORRADOR",
                List.of("MAT_CANTIDAD"));

        long seccionAjena = datos.seccion("B", "PRI-04");
        long planificacionAjena = datos.planificacion(seccionAjena, docente, "Plan ajeno");
        unidadAjena = datos.unidad(planificacionAjena, "Unidad ajena", null, null, null,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        datos.destino(planificacionAjena, seccionAjena);
        sesionAjena = datos.sesion(unidadAjena, 1, "Sesión ajena", "Propósito", "BORRADOR", List.of());

        token = login("flujo.planning@test.allinedu", SchoolTestData.CLAVE);
    }

    @Test
    void la_unidad_responde_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/units/{unitId}", unidad)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(unidad))
                .andExpect(jsonPath("$.title").value("Unidad de prueba"))
                .andExpect(jsonPath("$.situation").value("Situación significativa"))
                .andExpect(jsonPath("$.purpose").value("Propósito"))
                .andExpect(jsonPath("$.startDate").value("2026-09-01"))
                .andExpect(jsonPath("$.endDate").value("2026-10-15"))
                .andExpect(jsonPath("$.competencies[0].name").value("Resuelve problemas de cantidad"))
                .andExpect(jsonPath("$.competencies[0].sessions").value(2))
                .andExpect(jsonPath("$.sessions[0].number").value(1))
                .andExpect(jsonPath("$.sessions[0].title").value("S1"))
                .andExpect(jsonPath("$.sessions[0].approved").value(true))
                .andExpect(jsonPath("$.sessions[0].activities").value(2))
                .andExpect(jsonPath("$.sessions[0].openKnots").value(0))
                .andExpect(jsonPath("$.sessions[1].number").value(2))
                .andExpect(jsonPath("$.sessions[1].approved").value(false))
                .andExpect(jsonPath("$.sessions[1].activities").value(1));
    }

    @Test
    void el_documento_de_la_unidad_responde_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/units/{unitId}/document", unidad)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(unidad))
                .andExpect(jsonPath("$.title").value("Unidad de prueba"))
                .andExpect(jsonPath("$.startDate").value("2026-09-01"))
                .andExpect(jsonPath("$.endDate").value("2026-10-15"))
                .andExpect(jsonPath("$.info.ugel").value("UGEL Test"))
                .andExpect(jsonPath("$.info.institution").value("IE de prueba"))
                .andExpect(jsonPath("$.info.level").value("Primaria"))
                .andExpect(jsonPath("$.info.grade").value("4.º de primaria"))
                .andExpect(jsonPath("$.info.sections[0]").value("A"))
                .andExpect(jsonPath("$.info.teachers[0]").value("Rosa Quispe"))
                .andExpect(jsonPath("$.situation").value("Situación significativa"))
                .andExpect(jsonPath("$.guidingQuestion").value("¿Cómo resolvemos?"))
                .andExpect(jsonPath("$.purpose").value("Propósito"))
                .andExpect(jsonPath("$.approaches[0].name").value("Enfoque ambiental"))
                .andExpect(jsonPath("$.approaches[0].values[0]").value("Respeto a toda forma de vida"))
                .andExpect(jsonPath("$.approaches[0].attitudes[0]").value("Reutilizan materiales"))
                .andExpect(jsonPath("$.areas[0].name").value("Matemática"))
                .andExpect(jsonPath("$.areas[0].competencies[0].name").value("Resuelve problemas de cantidad"))
                .andExpect(jsonPath("$.areas[0].competencies[0].purpose").value("Dar vuelto"))
                .andExpect(jsonPath("$.areas[0].competencies[0].standard").value(notNullValue()))
                .andExpect(jsonPath("$.areas[0].competencies[0].capacities[0]").value(notNullValue()))
                .andExpect(jsonPath("$.areas[0].competencies[0].performances[0]").value(notNullValue()))
                .andExpect(jsonPath("$.areas[0].competencies[0].criteria[0]").value("Suma precios en soles"))
                .andExpect(jsonPath("$.areas[0].competencies[0].evidence").value("Calcula el vuelto"))
                .andExpect(jsonPath("$.areas[0].competencies[0].instruments[0].type").value("LISTA_COTEJO"));
    }

    @Test
    void una_unidad_de_otra_seccion_responde_404() throws Exception {
        mvc.perform(get("/api/v1/units/{unitId}", unidadAjena)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Unidad no encontrada o no asignada"));
    }

    @Test
    void la_sesion_responde_el_json_que_espera_la_web() throws Exception {
        mvc.perform(get("/api/v1/sessions/{sessionId}", sesionDetalle)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sesionDetalle))
                .andExpect(jsonPath("$.unitId").value(unidadSesiones))
                .andExpect(jsonPath("$.unitTitle").value("Unidad de prueba"))
                .andExpect(jsonPath("$.number").value(3))
                .andExpect(jsonPath("$.title").value("Sesión detallada"))
                .andExpect(jsonPath("$.purpose").value("Propósito detallado"))
                .andExpect(jsonPath("$.durationMinutes").value(nullValue()))
                .andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.generated").value(false))
                .andExpect(jsonPath("$.editedAt").value(nullValue()))
                .andExpect(jsonPath("$.approvedAt").value(nullValue()))
                .andExpect(jsonPath("$.competencies[0]").value("Resuelve problemas de cantidad"))
                .andExpect(jsonPath("$.criteria[0]").value("Suma precios en soles"))
                .andExpect(jsonPath("$.evidences[0].description").value("Calcula el vuelto"))
                .andExpect(jsonPath("$.evidences[0].format").value("ESCRITA"))
                .andExpect(jsonPath("$.instrument.name").value("Escala valorativa"))
                .andExpect(jsonPath("$.instrument.type").value("LISTA_COTEJO"))
                .andExpect(jsonPath("$.instrument.criteria[0].description").value("Escala de criterios"))
                .andExpect(jsonPath("$.instrument.criteria[0].levels[0].code").value("AD"))
                .andExpect(jsonPath("$.dua[0].title").value("Múltiples formas de representación"))
                .andExpect(jsonPath("$.dua[0].text").value("Usar imágenes"))
                .andExpect(jsonPath("$.dua[0].generated").value(true))
                .andExpect(jsonPath("$.approaches[0].title").value("Enfoque ambiental"))
                .andExpect(jsonPath("$.approaches[0].text").value("Reutilizan materiales"))
                .andExpect(jsonPath("$.approaches[0].generated").value(false))
                .andExpect(jsonPath("$.materials[0].name").value("Botellas"))
                .andExpect(jsonPath("$.materials[0].quantity").value(2))
                .andExpect(jsonPath("$.materials[0].required").value(false))
                .andExpect(jsonPath("$.materials[0].description").value(nullValue()))
                .andExpect(jsonPath("$.materials[0].generated").value(true))
                .andExpect(jsonPath("$.activities[0].order").value(1))
                .andExpect(jsonPath("$.activities[0].moment").value("INICIO"))
                .andExpect(jsonPath("$.activities[0].title").value("Saludo"))
                .andExpect(jsonPath("$.activities[0].instructions").value("Saludo y asistencia"))
                .andExpect(jsonPath("$.activities[0].minutes").value(5))
                .andExpect(jsonPath("$.activities[0].generated").value(false))
                .andExpect(jsonPath("$.regenerable").value(false))
                .andExpect(jsonPath("$.knots[0].type").value("PASOS"))
                .andExpect(jsonPath("$.knots[0].question").value("¿Cuáles son los pasos?"))
                .andExpect(jsonPath("$.knots[0].state").value("PENDIENTE"));
    }

    @Test
    void editar_la_sesion_guarda_los_cambios_y_limpia_los_textos() throws Exception {
        mvc.perform(put("/api/v1/sessions/{sessionId}", sesionEdicion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "  Sesión editada  ", "purpose": " ", "durationMinutes": 90,
                                 "evidence": "Evidencia editada", "activities": [
                                    {"id": %d, "moment": "INICIO", "title": "Inicio editado",
                                     "instructions": "Instrucciones editadas", "minutes": 10}
                                ]}""".formatted(actividadEdicion)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sesionEdicion))
                .andExpect(jsonPath("$.title").value("Sesión editada"))
                .andExpect(jsonPath("$.purpose").value(nullValue()))
                .andExpect(jsonPath("$.durationMinutes").value(90))
                .andExpect(jsonPath("$.evidences[0].description").value("Evidencia editada"))
                .andExpect(jsonPath("$.activities[0].id").value(actividadEdicion))
                .andExpect(jsonPath("$.activities[0].title").value("Inicio editado"))
                .andExpect(jsonPath("$.activities[0].instructions").value("Instrucciones editadas"))
                .andExpect(jsonPath("$.activities[0].minutes").value(10))
                .andExpect(jsonPath("$.editedAt").value(notNullValue()));
    }

    @Test
    void aprobar_la_sesion_la_deja_publicada() throws Exception {
        mvc.perform(post("/api/v1/sessions/{sessionId}/approval", sesionAprobacion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sesionAprobacion))
                .andExpect(jsonPath("$.approved").value(true))
                .andExpect(jsonPath("$.approvedAt").value(notNullValue()));
    }

    @Test
    void una_sesion_de_otra_seccion_responde_404() throws Exception {
        mvc.perform(get("/api/v1/sessions/{sessionId}", sesionAjena)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Unidad no encontrada o no asignada"));
    }

    @Test
    void un_momento_invalido_responde_400_con_su_mensaje() throws Exception {
        mvc.perform(put("/api/v1/sessions/{sessionId}", sesionEdicion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Sesión", "activities": [
                                    {"moment": "RECREO", "instructions": "Jugar", "minutes": 10}
                                ]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cada actividad va en inicio, desarrollo o cierre."));
    }

    @Test
    void un_titulo_vacio_responde_400() throws Exception {
        mvc.perform(put("/api/v1/sessions/{sessionId}", sesionEdicion)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "activities": []}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos inválidos"));
    }

    @Test
    void sin_token_responde_401() throws Exception {
        mvc.perform(get("/api/v1/units/{unitId}", unidad))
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
