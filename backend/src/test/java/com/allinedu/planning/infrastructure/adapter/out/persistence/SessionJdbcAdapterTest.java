package com.allinedu.planning.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.model.SessionEdit;
import com.allinedu.school.SchoolTestData;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class SessionJdbcAdapterTest {

    @Autowired
    SessionJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    PlanningTestData datos;
    long docente;
    long seccion;
    long unidad;
    long sesion;

    @BeforeEach
    void setUp() {
        SchoolTestData school = new SchoolTestData(jdbc);
        datos = new PlanningTestData(jdbc, school);
        String sufijo = UUID.randomUUID().toString();
        docente = datos.cuenta("Rosa", "Quispe", "sesion." + sufijo + "@test.allinedu");
        seccion = datos.seccion("A", "PRI-04");
        long planificacion = datos.planificacion(seccion, docente, "Plan " + sufijo);
        unidad = datos.unidad(planificacion, "Unidad", "Situación", "Propósito", "¿Pregunta?",
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        datos.destino(planificacion, seccion);
        datos.competencia(unidad, "MAT_CANTIDAD", "Propósito", "Evidencia");
        sesion = datos.sesion(unidad, 1, "Sesión original", "Propósito", "BORRADOR", List.of("MAT_CANTIDAD"));
    }

    @Test
    void editar_conserva_el_origen_de_la_actividad_no_tocada_y_reordena() {
        long inicio = datos.actividad(sesion, 1, "INICIO", null, "Saludo", null);
        datos.origenActividad(inicio, "GENERADA");
        long desarrollo = datos.actividad(sesion, 2, "DESARROLLO", "Leer", "Leer el texto", 20);
        datos.origenActividad(desarrollo, "GENERADA");
        long cierre = datos.actividad(sesion, 3, "CIERRE", null, "Cierre", null);
        datos.origenActividad(cierre, "GENERADA");
        Instant editadaAt = Instant.parse("2026-09-14T15:00:00Z");

        SessionEdit edit = new SessionEdit("Sesión editada", "Propósito editado", 90, null, List.of(
                new SessionEdit.ActivityEdit(inicio, "INICIO", null, "Saludo", null),
                new SessionEdit.ActivityEdit(desarrollo, "DESARROLLO", "Leer mejor", "Leer el texto", 20),
                new SessionEdit.ActivityEdit(null, "CIERRE", "Nuevo cierre", "Escribir el cierre", 10)));
        edit.validate();

        adapter.updateSession(sesion, unidad, edit, docente, editadaAt);

        assertThat(jdbc.queryForObject("select titulo from sesiones_planificadas where id = ?",
                String.class, sesion)).isEqualTo("Sesión editada");
        assertThat(instant(jdbc.queryForObject("select editada_at from sesiones_planificadas where id = ?",
                OffsetDateTime.class, sesion))).isEqualTo(editadaAt);

        List<Map<String, Object>> filas = jdbc.queryForList("""
                select id, numero_orden, titulo, origen, editada_at from actividades_sesion
                where sesion_id = ? order by numero_orden
                """, sesion);

        assertThat(filas).hasSize(3);
        assertThat(((Number) filas.get(0).get("id")).longValue()).isEqualTo(inicio);
        assertThat(((Number) filas.get(0).get("numero_orden")).intValue()).isEqualTo(1);
        assertThat(filas.get(0).get("origen")).isEqualTo("GENERADA");
        assertThat(filas.get(0).get("editada_at")).isNull();
        assertThat(((Number) filas.get(1).get("id")).longValue()).isEqualTo(desarrollo);
        assertThat(filas.get(1).get("origen")).isEqualTo("DOCENTE");
        assertThat(instant(filas.get(1).get("editada_at"))).isEqualTo(editadaAt);
        assertThat(filas.get(2).get("origen")).isEqualTo("DOCENTE");
        assertThat(instant(filas.get(2).get("editada_at"))).isEqualTo(editadaAt);
        assertThat(filas).extracting(fila -> ((Number) fila.get("id")).longValue()).doesNotContain(cierre);
    }

    @Test
    void la_evidencia_se_actualiza_borra_e_inserta() {
        datos.evidencia(sesion, "Evidencia original", "ESCRITA");
        Instant editadaAt = Instant.parse("2026-09-14T15:00:00Z");

        adapter.updateSession(sesion, unidad,
                new SessionEdit("T", null, null, "Evidencia nueva", List.of()), docente, editadaAt);
        assertThat(jdbc.queryForObject(
                "select descripcion from evidencias_previstas where sesion_id = ?", String.class, sesion))
                .isEqualTo("Evidencia nueva");

        adapter.updateSession(sesion, unidad,
                new SessionEdit("T", null, null, null, List.of()), docente, editadaAt);
        assertThat(jdbc.queryForObject(
                "select count(*) from evidencias_previstas where sesion_id = ?", Long.class, sesion)).isZero();

        adapter.updateSession(sesion, unidad,
                new SessionEdit("T", null, null, "Evidencia insertada", List.of()), docente, editadaAt);
        assertThat(jdbc.queryForObject(
                "select descripcion from evidencias_previstas where sesion_id = ?", String.class, sesion))
                .isEqualTo("Evidencia insertada");
    }

    @Test
    void aprobar_solo_desde_borrador_y_el_segundo_no_cambia_aprobada_at() {
        Instant primero = Instant.parse("2026-09-14T15:00:00Z");
        Instant segundo = primero.plusSeconds(60);

        adapter.approveSession(sesion, docente, primero);

        Map<String, Object> fila = jdbc.queryForMap(
                "select estado, aprobada_por, aprobada_at from sesiones_planificadas where id = ?", sesion);
        assertThat(fila.get("estado")).isEqualTo("PUBLICADA");
        assertThat(((Number) fila.get("aprobada_por")).longValue()).isEqualTo(docente);
        assertThat(instant(fila.get("aprobada_at"))).isEqualTo(primero);

        adapter.approveSession(sesion, docente, segundo);

        assertThat(instant(jdbc.queryForObject(
                "select aprobada_at from sesiones_planificadas where id = ?", OffsetDateTime.class, sesion)))
                .isEqualTo(primero);
    }

    @Test
    void si_falla_una_actividad_no_cambia_el_titulo_de_la_sesion() {
        SessionEdit edit = new SessionEdit("Título que no debe quedar", null, null, null, List.of(
                new SessionEdit.ActivityEdit(null, "INICIO", "x".repeat(200), "Instrucciones", null)));

        assertThatThrownBy(() -> adapter.updateSession(sesion, unidad, edit, docente,
                Instant.parse("2026-09-14T15:00:00Z")))
                .isInstanceOf(DataAccessException.class);

        assertThat(jdbc.queryForObject("select titulo from sesiones_planificadas where id = ?",
                String.class, sesion)).isEqualTo("Sesión original");
    }

    @Test
    void find_session_trae_todo_lo_de_la_sesion_y_los_nudos_del_ultimo_borrador() {
        long criterio = datos.criterio(unidad, "MAT_CANTIDAD", "Criterio de sesión", 1);
        long instrumento = datos.instrumento(unidad, "Escala", "LISTA_COTEJO");
        long criterioInstrumento = datos.criterioInstrumento(instrumento, criterio,
                "Criterio del instrumento", 1);
        datos.nivelInstrumento(criterioInstrumento, "AD", "Logro destacado", 1);
        datos.evidencia(sesion, "Calcula el vuelto", "ESCRITA");
        datos.dua(sesion, "REPRESENTACION", "Usar imágenes", "GENERADA");
        datos.enfoqueSesion(sesion, "EA", "Reutilizan materiales");
        datos.materialSesion(sesion, "Botellas", 2, "SUGERIDO", "GENERADA");
        long actividad = datos.actividad(sesion, 1, "INICIO", "Saludo", "Saludo y asistencia", 5);
        datos.origenActividad(actividad, "GENERADA");
        long generacion1 = datos.generacion(sesion, docente, "gemini", "{}");
        datos.nudo(sesion, generacion1, "MINUTOS", "¿Cuánto dura?", "fragmento", "PENDIENTE", null);
        long generacion2 = datos.generacion(sesion, docente, "gemini", "{}");
        datos.nudo(sesion, generacion2, "PASOS", "¿Cuáles son los pasos?", null, "PENDIENTE", null);

        SessionDetail detalle = adapter.findSession(sesion).orElseThrow();

        assertThat(detalle.id()).isEqualTo(sesion);
        assertThat(detalle.unitId()).isEqualTo(unidad);
        assertThat(detalle.unitTitle()).isEqualTo("Unidad");
        assertThat(detalle.number()).isEqualTo(1);
        assertThat(detalle.title()).isEqualTo("Sesión original");
        assertThat(detalle.purpose()).isEqualTo("Propósito");
        assertThat(detalle.status()).isEqualTo("BORRADOR");
        assertThat(detalle.generated()).isFalse();
        assertThat(detalle.competencies()).containsExactly("Resuelve problemas de cantidad");
        assertThat(detalle.criteria()).containsExactly("Criterio de sesión");
        assertThat(detalle.evidences())
                .containsExactly(new SessionDetail.Evidence("Calcula el vuelto", "ESCRITA"));
        assertThat(detalle.instrument()).isNotNull();
        assertThat(detalle.instrument().name()).isEqualTo("Escala");
        assertThat(detalle.instrument().type()).isEqualTo("LISTA_COTEJO");
        assertThat(detalle.instrument().criteria()).hasSize(1);
        assertThat(detalle.instrument().criteria().get(0).description())
                .isEqualTo("Criterio del instrumento");
        assertThat(detalle.instrument().criteria().get(0).levels())
                .containsExactly(new SessionDetail.Level("AD", "Logro destacado"));
        assertThat(detalle.dua()).containsExactly(
                new SessionDetail.Note("Múltiples formas de representación", "Usar imágenes", true));
        assertThat(detalle.approaches()).containsExactly(
                new SessionDetail.Note("Enfoque ambiental", "Reutilizan materiales", false));
        assertThat(detalle.materials()).containsExactly(
                new SessionDetail.Material("Botellas", 2, "SUGERIDO", null, true));
        assertThat(detalle.activities()).hasSize(1);
        assertThat(detalle.activities().get(0).order()).isEqualTo(1);
        assertThat(detalle.activities().get(0).moment()).isEqualTo("INICIO");
        assertThat(detalle.activities().get(0).title()).isEqualTo("Saludo");
        assertThat(detalle.activities().get(0).instructions()).isEqualTo("Saludo y asistencia");
        assertThat(detalle.activities().get(0).minutes()).isEqualTo(5);
        assertThat(detalle.activities().get(0).generated()).isTrue();
        assertThat(detalle.knots()).hasSize(1);
        assertThat(detalle.knots().get(0).type()).isEqualTo("PASOS");
        assertThat(detalle.knots().get(0).question()).isEqualTo("¿Cuáles son los pasos?");
    }

    private static Instant instant(Object value) {
        if (value instanceof OffsetDateTime time) {
            return time.toInstant();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        return null;
    }
}
