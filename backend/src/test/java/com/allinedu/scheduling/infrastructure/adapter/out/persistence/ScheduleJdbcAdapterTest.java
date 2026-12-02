package com.allinedu.scheduling.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import com.allinedu.scheduling.SchedulingTestData;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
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
@Import({TestcontainersConfig.class, ScheduleJdbcAdapter.class})
class ScheduleJdbcAdapterTest {

    private static final LocalDate MONDAY = LocalDate.of(2099, 3, 2);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);

    @Autowired
    ScheduleJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    SchoolTestData school;
    PlanningTestData planning;
    SchedulingTestData datos;
    long docente;
    long seccion;
    long unidad;
    long ofertaMat;

    @BeforeEach
    void setUp() {
        school = new SchoolTestData(jdbc);
        planning = new PlanningTestData(jdbc, school);
        datos = new SchedulingTestData(jdbc, school, planning);
        docente = planning.cuenta("Rosa", "Quispe", "schedule." + System.nanoTime() + "@test.allinedu");
        seccion = planning.seccion("A", "PRI-04");
        long planificacion = planning.planificacion(seccion, docente, "Plan " + System.nanoTime());
        unidad = planning.unidad(planificacion, "Unidad", "Situación", "Propósito", "¿Pregunta?",
                MONDAY, MONDAY.plusDays(14));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "MAT_CANTIDAD", "Propósito", "Evidencia");
        ofertaMat = datos.oferta(seccion, "MAT");
    }

    @Test
    void ordena_los_bloques_y_trae_sesion_y_resultado() {
        datos.asignacionArea(ofertaMat, docente);
        long bloqueLunes = datos.bloque(seccion, ofertaMat, 1, LocalTime.of(10, 0), LocalTime.of(11, 0));
        long bloqueMartes = datos.bloque(seccion, ofertaMat, 2, LocalTime.of(8, 0), LocalTime.of(9, 30));
        long ofertaCom = datos.oferta(seccion, "COM");
        datos.bloque(seccion, ofertaCom, 3, LocalTime.of(9, 0), LocalTime.of(10, 0));
        long sesion = planning.sesion(unidad, 1, "S1", "P", "PUBLICADA", List.of("MAT_CANTIDAD"));
        datos.planificarSesion(sesion, bloqueMartes, TUESDAY);
        datos.resultado(seccion, docente, sesion, bloqueMartes, TUESDAY, "REALIZADA");

        List<ScheduleBlock> bloques = adapter.findSchedule(seccion, docente, MONDAY);

        assertThat(bloques).hasSize(3);
        assertThat(bloques).extracting(ScheduleBlock::slotId)
                .containsExactly(bloqueLunes, bloqueMartes, bloques.get(2).slotId());
        assertThat(bloques.get(0).taughtByTeacher()).isTrue();
        assertThat(bloques.get(0).session()).isNull();
        assertThat(bloques.get(1).session().id()).isEqualTo(sesion);
        assertThat(bloques.get(1).outcome()).isEqualTo(ClassOutcome.LOGRADA);
        assertThat(bloques.get(2).taughtByTeacher()).isFalse();
        assertThat(adapter.findSessionAt(bloqueMartes, TUESDAY)).contains(sesion);
        assertThat(adapter.findOutcome(bloqueMartes, TUESDAY)).contains(ClassOutcome.LOGRADA);
        assertThat(adapter.findOutcome(bloqueLunes, MONDAY)).isEmpty();
    }

    @Test
    void find_teacher_classes_omite_los_dias_no_lectivos() {
        datos.asignacionArea(ofertaMat, docente);
        datos.bloque(seccion, ofertaMat, 2, LocalTime.of(8, 0), LocalTime.of(9, 30));
        datos.evento(seccion, "GESTION", MONDAY.plusDays(8), MONDAY.plusDays(8));

        var clases = adapter.findTeacherClasses(seccion, docente, MONDAY, MONDAY.plusDays(14));

        assertThat(clases).hasSize(1);
        assertThat(clases.get(0).date()).isEqualTo(TUESDAY);
    }

    @Test
    void find_slot_trae_su_area_y_si_lo_dicta_el_docente() {
        datos.asignacionArea(ofertaMat, docente);
        long bloque = datos.bloque(seccion, ofertaMat, 2, LocalTime.of(8, 0), LocalTime.of(9, 30));

        var slot = adapter.findSlot(bloque, seccion, docente).orElseThrow();

        assertThat(slot.id()).isEqualTo(bloque);
        assertThat(slot.area()).isEqualTo("Matemática");
        assertThat(slot.taughtByTeacher()).isTrue();
        assertThat(slot.fallsOn(TUESDAY)).isTrue();
        assertThat(slot.fallsOn(MONDAY)).isFalse();
    }
}
