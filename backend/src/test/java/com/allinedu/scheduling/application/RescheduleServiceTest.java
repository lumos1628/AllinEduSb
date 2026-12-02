package com.allinedu.scheduling.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.CoursePlan;
import com.allinedu.scheduling.domain.model.LearningUnit;
import com.allinedu.scheduling.domain.model.MotivoReacomodo;
import com.allinedu.scheduling.domain.model.RescheduleCommand;
import com.allinedu.scheduling.domain.model.RescheduleDecision;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.SessionMove;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.model.UnscheduledSession;
import com.allinedu.scheduling.domain.port.out.ClassSessionPort;
import com.allinedu.scheduling.domain.port.out.RescheduleRepositoryPort;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.scheduling.domain.port.out.UnitPlanPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class RescheduleServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 8L;
    private static final LocalDate TUESDAY = LocalDate.of(2026, 10, 20);
    private static final LocalDate THURSDAY = LocalDate.of(2026, 10, 22);
    private static final Instant AHORA = Instant.parse("2026-10-23T15:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneId.of("America/Lima"));
    private static final Slot MATH = new Slot(10L, SECCION, 2, LocalTime.of(8, 0), LocalTime.of(9, 30),
            1L, "Matemática", true);
    private static final LearningUnit UNIT = new LearningUnit(1L, 7, "Repartimos", null,
            LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 23), 0, 2);

    private final AtomicReference<RescheduleDecision> guardada = new AtomicReference<>();
    private final AtomicReference<List<SessionMove>> movidas = new AtomicReference<>();

    @Test
    void proponer_no_cambia_ninguna_fecha() {
        var service = service(List.of(cls(10L, TUESDAY, 101L), cls(11L, THURSDAY, null)));

        var proposal = service.propose(DOCENTE, SECCION, notAchieved(null));

        assertThat(proposal.plan().moves()).hasSize(1);
        assertThat(proposal.plan().moves().get(0).to().date()).isEqualTo(THURSDAY);
        assertThat(proposal.plan().moves().get(0).from().session().approved()).isTrue();
        assertThat(guardada.get()).isNull();
        assertThat(movidas.get()).isNull();
    }

    @Test
    void no_se_aplica_si_queda_algo_que_no_cabe_y_la_docente_no_eligio() {
        var service = service(List.of(cls(10L, TUESDAY, 101L), cls(11L, THURSDAY, 102L)));

        assertThatThrownBy(() -> service.decide(DOCENTE, SECCION, notAchieved(null), true, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Una sesión no cabe antes del fin de la unidad. Elige cuál queda sin fecha.");
        assertThat(guardada.get()).isNull();
        assertThat(movidas.get()).isNull();
    }

    @Test
    void al_aplicar_con_lo_que_eligio_guarda_la_decision_como_cambiada() {
        var service = service(List.of(cls(10L, TUESDAY, 101L), cls(11L, THURSDAY, 102L)));

        service.decide(DOCENTE, SECCION, notAchieved(List.of(102L)), true, AHORA.minusSeconds(40));

        var decision = guardada.get();
        assertThat(decision.applied()).isTrue();
        assertThat(decision.unchanged()).isFalse();
        assertThat(decision.shownAt()).isEqualTo(AHORA.minusSeconds(40));
        assertThat(decision.moves()).hasSize(2);
        assertThat(decision.postponed()).hasSize(1);
        assertThat(decision.postponed().get(0).from().date()).isEqualTo(TUESDAY);
        assertThat(movidas.get()).hasSize(2);
    }

    @Test
    void descartar_solo_guarda_la_decision() {
        var service = service(List.of(cls(10L, TUESDAY, 101L), cls(11L, THURSDAY, 102L)));

        service.decide(DOCENTE, SECCION, notAchieved(null), false, AHORA.plusSeconds(600));

        var decision = guardada.get();
        assertThat(decision.applied()).isFalse();
        assertThat(decision.shownAt()).isNull();
        assertThat(movidas.get()).isNull();
    }

    @Test
    void una_clase_que_no_se_dicto_todavia_no_se_puede_marcar_como_no_lograda() {
        LocalDate future = LocalDate.of(2026, 11, 3);
        var service = service(List.of());

        assertThatThrownBy(() -> service.propose(DOCENTE, SECCION,
                new RescheduleCommand(10L, future, MotivoReacomodo.NO_SE_LOGRO, false, null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Solo se puede marcar como no lograda una clase que ya se dictó.");
    }

    @Test
    void una_clase_que_dicta_otro_docente_no_se_reacomoda() {
        var other = new Slot(10L, SECCION, 2, LocalTime.of(8, 0), LocalTime.of(9, 30), 3L, "Inglés", false);
        var service = service(List.of(), other);

        assertThatThrownBy(() -> service.propose(DOCENTE, SECCION, notAchieved(null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Esta clase la dicta otro docente.");
    }

    private static RescheduleCommand notAchieved(List<Long> leaveOut) {
        return new RescheduleCommand(10L, TUESDAY, MotivoReacomodo.NO_SE_LOGRO, false, null, leaveOut);
    }

    private static ClassOccurrence cls(Long slotId, LocalDate date, Long sessionId) {
        var booked = sessionId == null ? null
                : new ClassOccurrence.Booked(sessionId, 1L, "Sesión " + sessionId, true);
        return new ClassOccurrence(slotId, date, LocalTime.of(8, 0), 1L, "Matemática", booked);
    }

    private RescheduleService service(List<ClassOccurrence> classes) {
        return service(classes, MATH);
    }

    private RescheduleService service(List<ClassOccurrence> classes, Slot slot) {
        ScheduleReadPort schedule = new ScheduleReadPort() {
            @Override
            public List<ScheduleBlock> findSchedule(Long sectionId, Long teacherId, LocalDate date) {
                return List.of();
            }

            @Override
            public List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from,
                                                            LocalDate to) {
                return List.of();
            }

            @Override
            public Optional<Slot> findSlot(Long slotId, Long sectionId, Long teacherId) {
                return Optional.of(slot);
            }

            @Override
            public Optional<Long> findSessionAt(Long slotId, LocalDate date) {
                return Optional.empty();
            }

            @Override
            public Optional<com.allinedu.scheduling.domain.model.ClassOutcome> findOutcome(Long slotId,
                                                                                            LocalDate date) {
                return Optional.empty();
            }
        };
        UnitPlanPort units = new UnitPlanPort() {
            @Override
            public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
                return Optional.of(UNIT);
            }

            @Override
            public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
                return Optional.of(UNIT.id());
            }

            @Override
            public Optional<LearningUnit> unit(Long unitId) {
                return Optional.of(UNIT);
            }

            @Override
            public List<UnscheduledSession> unscheduledSessions(Long unitId, Long areaId) {
                return List.of();
            }

            @Override
            public CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses) {
                return new CoursePlan(0, 0, List.of());
            }
        };
        RescheduleRepositoryPort repository = new RescheduleRepositoryPort() {
            @Override
            public List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from,
                                                            LocalDate to) {
                return classes;
            }

            @Override
            public void save(RescheduleDecision decision) {
                guardada.set(decision);
            }
        };
        ClassSessionPort sessions = new ClassSessionPort() {
            @Override
            public Long createForClass(Long unitId, Long areaId, Long slotId, int minutes, LocalDate date,
                                       String title, Long teacherId, Instant editedAt) {
                return null;
            }

            @Override
            public void assignToClass(Long unitId, Long areaId, Long sessionId, Long slotId, LocalDate date) {
            }

            @Override
            public void moveSessions(List<SessionMove> moves) {
                movidas.set(moves);
            }
        };
        return new RescheduleService((teacherId, sectionId) -> {
        }, schedule, units, repository, sessions, RELOJ);
    }
}
