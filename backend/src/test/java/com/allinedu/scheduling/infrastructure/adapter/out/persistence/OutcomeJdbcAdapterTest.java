package com.allinedu.scheduling.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.allinedu.scheduling.SchedulingTestData;
import com.allinedu.scheduling.domain.model.Slot;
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
@Import({TestcontainersConfig.class, OutcomeJdbcAdapter.class})
class OutcomeJdbcAdapterTest {

    private static final LocalDate MONDAY = LocalDate.of(2099, 3, 2);

    @Autowired
    OutcomeJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    PlanningTestData planning;
    SchedulingTestData datos;
    long seccion;
    long docente;
    long bloque;
    long s1;
    long s2;
    Slot slot;

    @BeforeEach
    void setUp() {
        SchoolTestData school = new SchoolTestData(jdbc);
        planning = new PlanningTestData(jdbc, school);
        datos = new SchedulingTestData(jdbc, school, planning);
        docente = planning.cuenta("Rosa", "Quispe", "outcome." + System.nanoTime() + "@test.allinedu");
        seccion = planning.seccion("A", "PRI-04");
        long planificacion = planning.planificacion(seccion, docente, "Plan " + System.nanoTime());
        long unidad = planning.unidad(planificacion, "Unidad", null, null, null,
                MONDAY, MONDAY.plusDays(14));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", null, null);
        long oferta = datos.oferta(seccion, "MAT");
        bloque = datos.bloque(seccion, oferta, 1, LocalTime.of(8, 0), LocalTime.of(9, 30));
        s1 = planning.sesion(unidad, 1, "S1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        s2 = planning.sesion(unidad, 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        datos.planificarSesion(s1, bloque, MONDAY);
        slot = new Slot(bloque, seccion, 1, LocalTime.of(8, 0), LocalTime.of(9, 30), 1L, "Matemática", true);
    }

    @Test
    void mark_achieved_hace_upsert() {
        adapter.markAchieved(seccion, slot, MONDAY, s1, docente);
        adapter.markAchieved(seccion, slot, MONDAY, s2, docente);

        assertThat(jdbc.queryForObject("""
                select count(*) from ejecuciones_sesion where horario_id = ? and fecha = ? and estado = 'REALIZADA'
                """, Long.class, bloque, MONDAY)).isEqualTo(1);
        assertThat(jdbc.queryForObject("""
                select sesion_planificada_id from ejecuciones_sesion where horario_id = ? and fecha = ?
                """, Long.class, bloque, MONDAY)).isEqualTo(s2);
    }

    @Test
    void clear_achieved_no_borra_una_aplazada() {
        datos.resultado(seccion, docente, s1, bloque, MONDAY, "REPROGRAMADA");

        boolean borrada = adapter.clearAchieved(bloque, MONDAY);

        assertThat(borrada).isFalse();
        assertThat(jdbc.queryForObject("""
                select count(*) from ejecuciones_sesion where horario_id = ? and fecha = ? and estado = 'REPROGRAMADA'
                """, Long.class, bloque, MONDAY)).isEqualTo(1);
    }
}
