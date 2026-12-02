package com.allinedu.drafting.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.TestcontainersConfig;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.model.Knot;
import com.allinedu.drafting.domain.model.WovenDraft;
import com.allinedu.drafting.domain.port.out.DraftSavePort;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import java.time.LocalDate;
import java.util.List;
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
class DraftSaveAdapterTest {

    @Autowired
    DraftSavePort savePort;

    @Autowired
    JdbcTemplate jdbc;

    PlanningTestData datos;
    long docente;
    long unidad;
    long sesion;

    @BeforeEach
    void setUp() {
        SchoolTestData school = new SchoolTestData(jdbc);
        datos = new PlanningTestData(jdbc, school);
        String suffix = UUID.randomUUID().toString();
        docente = datos.cuenta("Rosa", "Quispe", "save." + suffix + "@test.allinedu");
        long seccion = datos.seccion("A", "PRI-04");
        long planificacion = datos.planificacion(seccion, docente, "Plan " + suffix);
        unidad = datos.unidad(planificacion, "Unidad", "Situación", "Propósito", "¿Pregunta?",
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        datos.destino(planificacion, seccion);
        datos.competencia(unidad, "MAT_CANTIDAD", "Propósito", "Evidencia");
        sesion = datos.sesion(unidad, 1, "Sesión original", "Propósito", "BORRADOR",
                List.of("MAT_CANTIDAD"));
    }

    @Test
    void guarda_contenido_en_planning_y_generacion_con_nudos_en_drafting() {
        WovenDraft woven = woven(List.of(new Knot(null, Knot.ASSUMPTION, "Supuse que hay una feria.", "la feria",
                Knot.PENDING, null)));

        savePort.save(sesion, unidad, docente, woven);

        assertThat(jdbc.queryForObject("""
                select origen from sesiones_planificadas where id = ?""", String.class, sesion))
                .isEqualTo("GENERADA");
        assertThat(jdbc.queryForObject("""
                select estado from sesiones_planificadas where id = ?""", String.class, sesion))
                .isEqualTo("BORRADOR");
        assertThat(jdbc.queryForObject("""
                select aprobada_por from sesiones_planificadas where id = ?""", Long.class, sesion)).isNull();

        assertThat(jdbc.queryForObject("""
                select count(*) from actividades_sesion where sesion_id = ?""", Long.class, sesion)).isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                select origen from actividades_sesion where sesion_id = ? order by numero_orden limit 1""",
                String.class, sesion)).isEqualTo("GENERADA");

        assertThat(jdbc.queryForObject("""
                select descripcion from evidencias_previstas where sesion_id = ?""", String.class, sesion))
                .isEqualTo("Ficha resuelta");
        assertThat(jdbc.queryForObject("""
                select count(*) from sesiones_dua where sesion_id = ? and origen = 'GENERADA'""",
                Long.class, sesion)).isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                select descripcion from sesiones_materiales where sesion_id = ?""", String.class, sesion))
                .isEqualTo("Tiras de papel");

        assertThat(jdbc.queryForObject("""
                select modelo from generaciones_sesion where sesion_id = ?""", String.class, sesion))
                .isEqualTo("gemini-x");
        assertThat(jdbc.queryForObject("""
                select version_prompt from generaciones_sesion where sesion_id = ?""", String.class, sesion))
                .isEqualTo("telar-6");
        assertThat(jdbc.queryForObject("""
                select intentos from generaciones_sesion where sesion_id = ?""", Integer.class, sesion))
                .isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                select duracion_ms from generaciones_sesion where sesion_id = ?""", Integer.class, sesion))
                .isEqualTo(1234);
        assertThat(jdbc.queryForObject("""
                select count(*) from nudos_sesion where sesion_id = ?""", Long.class, sesion)).isEqualTo(1);
    }

    @Test
    void si_falla_al_insertar_los_nudos_no_queda_el_contenido_nuevo() {
        long actividadOriginal = datos.actividad(sesion, 1, "INICIO", "Original", "Lo escribió la docente", 90);
        WovenDraft woven = woven(List.of(new Knot(null, "MALO", "No debería guardarse", null,
                Knot.PENDING, null)));

        assertThatThrownBy(() -> savePort.save(sesion, unidad, docente, woven))
                .isInstanceOf(DataAccessException.class);

        List<Long> actividades = jdbc.queryForList(
                "select id from actividades_sesion where sesion_id = ? order by numero_orden", Long.class, sesion);
        assertThat(actividades).containsExactly(actividadOriginal);
        assertThat(jdbc.queryForObject("""
                select origen from sesiones_planificadas where id = ?""", String.class, sesion))
                .isEqualTo("DOCENTE");
        assertThat(jdbc.queryForObject("""
                select estado from sesiones_planificadas where id = ?""", String.class, sesion))
                .isEqualTo("BORRADOR");
        assertThat(jdbc.queryForObject("""
                select count(*) from generaciones_sesion where sesion_id = ?""", Long.class, sesion)).isZero();
        assertThat(jdbc.queryForObject("""
                select count(*) from nudos_sesion where sesion_id = ?""", Long.class, sesion)).isZero();
        assertThat(jdbc.queryForObject("""
                select count(*) from evidencias_previstas where sesion_id = ?""", Long.class, sesion)).isZero();
    }

    private static WovenDraft woven(List<Knot> knots) {
        GeneratedDraft draft = new GeneratedDraft("Ficha resuelta", List.of(
                new GeneratedDraft.Activity("INICIO", "Propósito", "Se comunican los criterios.", 15, null),
                new GeneratedDraft.Activity("DESARROLLO", "Reparto", "Reparten en grupos.", 75, null)),
                List.of(new GeneratedDraft.Dua("REPRESENTACION", "Con tiras."),
                        new GeneratedDraft.Dua("ACCION_EXPRESION", "Oral o escrito."),
                        new GeneratedDraft.Dua("COMPROMISO", " ")),
                List.of(new GeneratedDraft.Material("Tiras de papel", 26, false)),
                List.of(), "gemini-x", "telar-6");
        return new WovenDraft(draft, knots, java.util.Arrays.asList(null, null), null,
                List.of("Más corta"), 2, 1234);
    }
}
