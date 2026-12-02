package com.allinedu.planning.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, UnitCalendarJdbcAdapter.class})
class UnitCalendarJdbcAdapterTest {

    private static final LocalDate MONDAY = LocalDate.of(2099, 3, 2);

    @Autowired
    UnitCalendarJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    SchoolTestData school;
    PlanningTestData datos;
    long seccion;
    long unidad;
    long areaMat;

    @BeforeEach
    void setUp() {
        school = new SchoolTestData(jdbc);
        datos = new PlanningTestData(jdbc, school);
        long docente = datos.cuenta("Rosa", "Quispe", "calendar." + System.nanoTime() + "@test.allinedu");
        seccion = datos.seccion("A", "PRI-04");
        long planificacion = datos.planificacion(seccion, docente, "Plan " + System.nanoTime());
        unidad = datos.unidad(planificacion, "Unidad", "Situación", "Propósito", "¿Pregunta?",
                MONDAY, MONDAY.plusDays(14));
        datos.destino(planificacion, seccion);
        datos.competencia(unidad, "MAT_CANTIDAD", "Propósito", "Evidencia");
        datos.sesion(unidad, 1, "S1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        datos.sesion(unidad, 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        areaMat = jdbc.queryForObject(
                "select id from areas_curriculares where codigo = 'MAT'", Long.class);
    }

    @Test
    void lee_la_unidad_actual_y_la_que_cubre_la_fecha() {
        var actual = adapter.currentOrNextUnit(seccion, MONDAY.plusDays(3)).orElseThrow();
        var cubre = adapter.unitCovering(seccion, MONDAY.plusDays(3)).orElseThrow();
        var porId = adapter.unit(unidad).orElseThrow();

        assertThat(actual.id()).isEqualTo(unidad);
        assertThat(actual.title()).isEqualTo("Unidad");
        assertThat(actual.totalSessions()).isEqualTo(2);
        assertThat(cubre).isEqualTo(unidad);
        assertThat(porId.title()).isEqualTo("Unidad");
        assertThat(porId.startDate()).isEqualTo(MONDAY);
    }

    @Test
    void lee_las_sesiones_sin_fecha_del_area_y_el_plan_del_curso() {
        var sesiones = adapter.unscheduledSessions(unidad, areaMat);
        var plan = adapter.coursePlan(unidad, areaMat, 5);

        assertThat(sesiones).extracting(s -> s.number()).containsExactly(1, 2);
        assertThat(sesiones).allMatch(s -> s.status().equals("BORRADOR"));
        assertThat(plan.total()).isEqualTo(5);
        assertThat(plan.defined()).isEqualTo(2);
        assertThat(plan.pending()).hasSize(2);
        assertThat(plan.pending()).extracting(s -> s.number()).containsExactly(1, 2);
    }
}
