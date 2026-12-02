package com.allinedu.scheduling.infrastructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.allinedu.scheduling.SchedulingTestData;
import com.allinedu.scheduling.domain.model.MotivoReacomodo;
import com.allinedu.scheduling.domain.model.RescheduleCommand;
import com.allinedu.scheduling.domain.port.in.RescheduleUseCase;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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
class RescheduleAtomicityIntegrationTest {

    @Autowired
    RescheduleUseCase rescheduleUseCase;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void si_falla_al_guardar_el_reacomodo_ninguna_sesion_cambia() {
        SchoolTestData school = new SchoolTestData(jdbc);
        PlanningTestData planning = new PlanningTestData(jdbc, school);
        SchedulingTestData datos = new SchedulingTestData(jdbc, school, planning);
        long docente = planning.cuenta("Rosa", "Quispe", "atomic." + System.nanoTime() + "@test.allinedu");
        long seccion = planning.seccion("A", "PRI-04");
        planning.asignacion(docente, seccion);
        long planificacion = planning.planificacion(seccion, docente, "Plan " + System.nanoTime());
        LocalDate monday = LocalDate.of(2026, 9, 14);
        long unidad = planning.unidad(planificacion, "Unidad", null, null, null, monday, monday.plusDays(14));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", null, null);
        long oferta = datos.oferta(seccion, "MAT");
        datos.asignacionArea(oferta, docente);
        long bloque = datos.bloque(seccion, oferta, 1, LocalTime.of(8, 0), LocalTime.of(9, 30));
        datos.bloque(seccion, oferta, 4, LocalTime.of(8, 0), LocalTime.of(9, 30));
        long sesion = planning.sesion(unidad, 1, "S1", "P1", "BORRADOR", List.of("MAT_CANTIDAD"));
        datos.planificarSesion(sesion, bloque, monday);

        RescheduleCommand command = new RescheduleCommand(bloque, monday, MotivoReacomodo.ACTIVIDAD,
                false, "x".repeat(200), null);

        assertThatThrownBy(() -> rescheduleUseCase.decide(docente, seccion, command, true, null))
                .isInstanceOf(DataAccessException.class);

        assertThat(jdbc.queryForObject("select fecha from sesiones_planificadas where id = ?",
                LocalDate.class, sesion)).isEqualTo(monday);
        assertThat(jdbc.queryForObject("select count(*) from reacomodos", Long.class)).isZero();
    }
}
