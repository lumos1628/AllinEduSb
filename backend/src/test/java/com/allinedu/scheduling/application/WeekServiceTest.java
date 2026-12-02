package com.allinedu.scheduling.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.CoursePlan;
import com.allinedu.scheduling.domain.model.CourseSession;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.model.UnscheduledSession;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class WeekServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 8L;
    private static final LocalDate MONDAY = LocalDate.of(2099, 3, 2);
    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2099-03-02T12:00:00Z"), ZoneId.of("America/Lima"));

    @Test
    void la_clase_libre_recibe_la_sesion_que_le_toca_de_su_curso() {
        var unit = unit();
        var block = new ScheduleBlock(10L, 1, LocalTime.of(8, 0), LocalTime.of(9, 30), "Matemática",
                true, null);
        var schedule = schedule(List.of(block), List.of(
                free(10L, MONDAY, 1L, "Matemática"),
                free(10L, MONDAY.plusDays(7), 1L, "Matemática")));
        var units = units(Optional.of(unit), area -> new CoursePlan(7, 5, List.of(
                new CourseSession(50L, 5, 7, "Tiempo por puesto"))));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, MONDAY);

        var weekBlock = week.blocks().get(0);
        assertThat(weekBlock.suggestion().number()).isEqualTo(5);
        assertThat(weekBlock.suggestion().total()).isEqualTo(7);
        assertThat(weekBlock.suggestion().title()).isEqualTo("Tiempo por puesto");
        assertThat(weekBlock.schedule().session()).isNull();
    }

    @Test
    void sin_date_usa_el_hoy_del_clock() {
        var schedule = schedule(List.of(), List.of());
        var units = units(Optional.empty(), area -> new CoursePlan(0, 0, List.of()));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, null);

        assertThat(week.today()).isEqualTo(MONDAY);
        assertThat(week.weekStart()).isEqualTo(MONDAY);
    }

    @Test
    void semana_sin_unidad_deja_los_bloques_sin_sugerencia_y_unit_nulo() {
        var block = new ScheduleBlock(10L, 1, LocalTime.of(8, 0), LocalTime.of(9, 30), "Matemática",
                true, null);
        var schedule = schedule(List.of(block), List.of());
        var units = units(Optional.empty(), area -> new CoursePlan(0, 0, List.of()));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, MONDAY);

        assertThat(week.unit()).isNull();
        assertThat(week.blocks()).hasSize(1);
        assertThat(week.blocks().get(0).suggestion()).isNull();
    }

    @Test
    void la_clase_aplazada_lleva_su_resultado_y_la_sesion_que_se_aplazo() {
        var postponed = new ScheduleBlock.ScheduledSession(3L, 1L, 2, 8, "Damos vuelto", "PUBLICADA", 8);
        var lograda = new ScheduleBlock.ScheduledSession(4L, 1L, 1, 8, "Leemos", "BORRADOR", 5);
        var blocks = List.of(
                new ScheduleBlock(10L, 1, LocalTime.of(8, 0), LocalTime.of(9, 30), "Matemática", true, null,
                        ClassOutcome.APLAZADA, postponed, null),
                new ScheduleBlock(11L, 2, LocalTime.of(8, 0), LocalTime.of(9, 30), "Comunicación", true,
                        lograda, ClassOutcome.LOGRADA, null, null));
        var schedule = schedule(blocks, List.of());
        var units = units(Optional.empty(), area -> new CoursePlan(0, 0, List.of()));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, MONDAY);

        var aplazada = week.blocks().get(0);
        assertThat(aplazada.schedule().outcome()).isEqualTo(ClassOutcome.APLAZADA);
        assertThat(aplazada.schedule().session()).isNull();
        assertThat(aplazada.schedule().postponed().id()).isEqualTo(3L);
        assertThat(aplazada.schedule().postponed().number()).isEqualTo(2);
        var logradaBlock = week.blocks().get(1);
        assertThat(logradaBlock.schedule().outcome()).isEqualTo(ClassOutcome.LOGRADA);
        assertThat(logradaBlock.schedule().session().id()).isEqualTo(4L);
        assertThat(logradaBlock.schedule().postponed()).isNull();
    }

    @Test
    void la_sesion_que_llego_por_una_clase_no_lograda_sabe_de_que_fecha_vino() {
        var moved = new ScheduleBlock.ScheduledSession(3L, 1L, 2, 8, "Damos vuelto", "PUBLICADA", 8);
        var blocks = List.of(
                new ScheduleBlock(10L, 3, LocalTime.of(8, 0), LocalTime.of(9, 30), "Matemática", true, moved,
                        null, null, LocalDate.of(2026, 10, 19)),
                new ScheduleBlock(11L, 4, LocalTime.of(8, 0), LocalTime.of(9, 30), "Comunicación", true,
                        new ScheduleBlock.ScheduledSession(4L, 1L, 1, 8, "Leemos", "BORRADOR", 5)));
        var schedule = schedule(blocks, List.of());
        var units = units(Optional.empty(), area -> new CoursePlan(0, 0, List.of()));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, MONDAY);

        assertThat(week.blocks().get(0).schedule().postponedFrom()).isEqualTo(LocalDate.of(2026, 10, 19));
        assertThat(week.blocks().get(0).schedule().session().id()).isEqualTo(3L);
        assertThat(week.blocks().get(1).schedule().postponedFrom()).isNull();
    }

    @Test
    void el_total_de_cada_sesion_es_cuantas_clases_tiene_su_curso_en_la_unidad() {
        var unit = unit();
        var science = new ScheduleBlock.ScheduledSession(3L, 1L, 1, 2, "Probamos materiales", "BORRADOR", 5);
        var otherUnit = new ScheduleBlock.ScheduledSession(9L, 2L, 1, 2, "De otra unidad", "BORRADOR", 5);
        var blocks = List.of(
                new ScheduleBlock(10L, 2, LocalTime.of(9, 45), LocalTime.of(11, 15),
                        "Ciencia y Tecnología", true, science),
                new ScheduleBlock(11L, 3, LocalTime.of(9, 45), LocalTime.of(11, 15),
                        "Ciencia y Tecnología", true, otherUnit));
        var classes = java.util.stream.IntStream.range(0, 8)
                .mapToObj(i -> new ClassOccurrence(10L,
                        MONDAY.plusDays(7L * (i / 2) + (i % 2) * 2), LocalTime.of(9, 45), 4L,
                        "Ciencia y Tecnología", null))
                .toList();
        var schedule = schedule(blocks, classes);
        var units = units(Optional.of(unit), area -> new CoursePlan(0, 0, List.of()));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, MONDAY);

        assertThat(week.blocks().get(0).schedule().session().total()).isEqualTo(8);
        assertThat(week.blocks().get(0).schedule().session().number()).isEqualTo(1);
        assertThat(week.blocks().get(1).schedule().session().total()).isEqualTo(2);
    }

    @Test
    void incluye_la_unidad_con_su_avance() {
        var unit = new LearningUnit(1L, 7, "Repartimos en partes iguales", "La olla común",
                LocalDate.of(2099, 3, 2), LocalDate.of(2099, 3, 27), 4, 12);
        var schedule = schedule(List.of(), List.of());
        var units = units(Optional.of(unit), area -> new CoursePlan(0, 0, List.of()));

        var week = service(schedule, units).getWeek(DOCENTE, SECCION, MONDAY);

        assertThat(week.unit().title()).isEqualTo("Repartimos en partes iguales");
        assertThat(week.unit().number()).isEqualTo(7);
        assertThat(week.unit().approvedSessions()).isEqualTo(4);
        assertThat(week.unit().totalSessions()).isEqualTo(12);
    }

    private static WeekService service(ScheduleReadPort schedule, UnitPlanPort units) {
        return new WeekService((teacherId, sectionId) -> {
        }, schedule, units, RELOJ);
    }

    private static LearningUnit unit() {
        return new LearningUnit(1L, 8, "Hacemos juguetes", null, MONDAY, MONDAY.plusDays(25), 0, 4);
    }

    private static ClassOccurrence free(Long slot, LocalDate date, Long areaId, String area) {
        return new ClassOccurrence(slot, date, LocalTime.of(8, 0), areaId, area, null);
    }

    private static ScheduleReadPort schedule(List<ScheduleBlock> blocks, List<ClassOccurrence> classes) {
        return new ScheduleReadPort() {
            @Override
            public List<ScheduleBlock> findSchedule(Long sectionId, Long teacherId, LocalDate date) {
                return blocks;
            }

            @Override
            public List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from,
                                                            LocalDate to) {
                return classes;
            }

            @Override
            public Optional<Slot> findSlot(Long slotId, Long sectionId, Long teacherId) {
                return Optional.empty();
            }

            @Override
            public Optional<Long> findSessionAt(Long slotId, LocalDate date) {
                return Optional.empty();
            }

            @Override
            public Optional<ClassOutcome> findOutcome(Long slotId, LocalDate date) {
                return Optional.empty();
            }
        };
    }

    private static UnitPlanPort units(Optional<LearningUnit> current,
                                      Function<Long, CoursePlan> plans) {
        return new UnitPlanPort() {
            @Override
            public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
                return current;
            }

            @Override
            public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
                return current.map(LearningUnit::id);
            }

            @Override
            public Optional<LearningUnit> unit(Long unitId) {
                return current;
            }

            @Override
            public List<UnscheduledSession> unscheduledSessions(Long unitId, Long areaId) {
                return List.of();
            }

            @Override
            public CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses) {
                return plans.apply(areaId);
            }
        };
    }
}
