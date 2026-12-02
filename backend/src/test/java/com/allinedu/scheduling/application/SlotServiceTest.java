package com.allinedu.scheduling.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.CoursePlan;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.model.UnscheduledSession;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SlotServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 8L;
    private static final LocalDate TODAY = LocalDate.of(2099, 3, 2);
    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2099-03-02T12:00:00Z"), ZoneId.of("America/Lima"));

    @Test
    void las_clases_pasadas_sin_sesion_se_cuentan_como_sesiones_atrasadas() {
        var unit = new LearningUnit(1L, 7, "Feria", null, TODAY.minusDays(14), TODAY.plusDays(14), 0, 3);
        var slot = new Slot(10L, SECCION, TODAY.getDayOfWeek().getValue(), LocalTime.of(8, 0),
                LocalTime.of(9, 30), 1L, "Matemática", true);
        var classes = List.of(
                new ClassOccurrence(10L, TODAY.minusDays(14), LocalTime.of(8, 0), 1L, "Matemática", null),
                new ClassOccurrence(10L, TODAY.minusDays(7), LocalTime.of(8, 0), 1L, "Matemática", null));
        var candidates = List.of(
                new UnscheduledSession(21L, 1, "Uno", null, "BORRADOR", List.of(), 0, 0),
                new UnscheduledSession(22L, 2, "Dos", null, "BORRADOR", List.of(), 0, 0),
                new UnscheduledSession(23L, 3, "Tres", null, "BORRADOR", List.of(), 0, 0));

        var options = service(slot, classes, unit, candidates).getOptions(DOCENTE, SECCION, 10L, TODAY);

        assertThat(options.overdue()).isEqualTo(2);
        assertThat(options.turn()).isEqualTo(2);
        assertThat(options.candidates()).hasSize(3);
        assertThat(options.unitTitle()).isEqualTo("Feria");
    }

    @Test
    void un_bloque_inexistente_responde_404() {
        var service = service(null, List.of(), null, List.of());

        assertThatThrownBy(() -> service.getOptions(DOCENTE, SECCION, 99L, TODAY))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Bloque del horario no encontrado");
    }

    @Test
    void un_bloque_de_otro_docente_responde_400() {
        var slot = new Slot(10L, SECCION, TODAY.getDayOfWeek().getValue(), LocalTime.of(11, 30),
                LocalTime.of(13, 0), 9L, "Educación Física", false);

        assertThatThrownBy(() -> service(slot, List.of(), null, List.of())
                .getOptions(DOCENTE, SECCION, 10L, TODAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Esta clase la dicta otro docente.");
    }

    @Test
    void un_dia_que_no_corresponde_responde_400() {
        var slot = new Slot(10L, SECCION, TODAY.getDayOfWeek().getValue(), LocalTime.of(8, 0),
                LocalTime.of(9, 30), 1L, "Matemática", true);

        assertThatThrownBy(() -> service(slot, List.of(), null, List.of())
                .getOptions(DOCENTE, SECCION, 10L, TODAY.plusDays(1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Ese bloque no se dicta en la fecha indicada.");
    }

    private static SlotService service(Slot slot, List<ClassOccurrence> classes, LearningUnit unit,
                                       List<UnscheduledSession> candidates) {
        ScheduleReadPort schedule = new ScheduleReadPort() {
            @Override
            public List<ScheduleBlock> findSchedule(Long sectionId, Long teacherId, LocalDate date) {
                return List.of();
            }

            @Override
            public List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from,
                                                            LocalDate to) {
                return classes;
            }

            @Override
            public Optional<Slot> findSlot(Long slotId, Long sectionId, Long teacherId) {
                return Optional.ofNullable(slot);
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
        UnitPlanPort units = new UnitPlanPort() {
            @Override
            public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
                return Optional.ofNullable(unit);
            }

            @Override
            public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
                return Optional.ofNullable(unit).map(LearningUnit::id);
            }

            @Override
            public Optional<LearningUnit> unit(Long unitId) {
                return Optional.ofNullable(unit);
            }

            @Override
            public List<UnscheduledSession> unscheduledSessions(Long unitId, Long areaId) {
                return candidates;
            }

            @Override
            public CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses) {
                return new CoursePlan(0, 0, List.of());
            }
        };
        return new SlotService((teacherId, sectionId) -> {
        }, schedule, units, RELOJ);
    }
}
