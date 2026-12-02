package com.allinedu.planning.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.planning.domain.model.SessionMove;
import com.allinedu.school.SchoolTestData;
import com.allinedu.scheduling.SchedulingTestData;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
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
@Import({TestcontainersConfig.class, ClassSessionJdbcAdapter.class})
class ClassSessionJdbcAdapterTest {

    private static final LocalDate MONDAY = LocalDate.of(2099, 3, 2);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);

    @Autowired
    ClassSessionJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    PlanningTestData planning;
    SchedulingTestData datos;
    long seccion;
    long unidad;
    long docente;
    long areaMat;
    long bloqueLunes;
    long bloqueMartes;

    @BeforeEach
    void setUp() {
        SchoolTestData school = new SchoolTestData(jdbc);
        planning = new PlanningTestData(jdbc, school);
        datos = new SchedulingTestData(jdbc, school, planning);
        docente = planning.cuenta("Rosa", "Quispe", "classsession." + System.nanoTime() + "@test.allinedu");
        seccion = planning.seccion("A", "PRI-04");
        long planificacion = planning.planificacion(seccion, docente, "Plan " + System.nanoTime());
        unidad = planning.unidad(planificacion, "Unidad", "Situación", "Propósito", "¿Pregunta?",
                MONDAY, MONDAY.plusDays(14));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", "Propósito", "Evidencia");
        long oferta = datos.oferta(seccion, "MAT");
        bloqueLunes = datos.bloque(seccion, oferta, 1, LocalTime.of(8, 0), LocalTime.of(9, 30));
        bloqueMartes = datos.bloque(seccion, oferta, 2, LocalTime.of(8, 0), LocalTime.of(9, 30));
        areaMat = jdbc.queryForObject("select id from areas_curriculares where codigo = 'MAT'", Long.class);
    }

    @Test
    void create_for_class_hereda_las_competencias_del_area() {
        Long sesion = adapter.createForClass(unidad, areaMat, bloqueLunes, 90, MONDAY,
                "Matemática del lunes 2", docente, Instant.parse("2026-10-20T15:00:00Z"));

        Long competencia = jdbc.queryForObject("""
                select competencia_id from experiencias_competencias where experiencia_id = ?
                """, Long.class, unidad);
        assertThat(jdbc.queryForObject("""
                select count(*) from sesiones_competencias where sesion_id = ? and competencia_id = ?
                """, Long.class, sesion, competencia)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select fecha from sesiones_planificadas where id = ?",
                LocalDate.class, sesion)).isEqualTo(MONDAY);
    }

    @Test
    void move_sessions_intercambia_dos_sesiones_sin_chocar_con_el_indice_unico() {
        long s1 = planning.sesion(unidad, 1, "S1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        long s2 = planning.sesion(unidad, 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        datos.planificarSesion(s1, bloqueLunes, MONDAY);
        datos.planificarSesion(s2, bloqueMartes, TUESDAY);

        adapter.moveSessions(List.of(new SessionMove(s1, bloqueMartes, TUESDAY),
                new SessionMove(s2, bloqueLunes, MONDAY)));

        assertThat(jdbc.queryForObject("select experiencia_id from sesiones_planificadas where id = ?",
                Long.class, s1)).isEqualTo(unidad);
        assertThat(jdbc.queryForObject("select fecha from sesiones_planificadas where id = ?",
                LocalDate.class, s1)).isEqualTo(TUESDAY);
        assertThat(jdbc.queryForObject("select fecha from sesiones_planificadas where id = ?",
                LocalDate.class, s2)).isEqualTo(MONDAY);
    }
}
