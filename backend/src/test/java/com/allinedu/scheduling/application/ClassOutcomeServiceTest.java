package com.allinedu.scheduling.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.out.ClassOutcomePort;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class ClassOutcomeServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 8L;
    private static final LocalDate TUESDAY = LocalDate.of(2026, 10, 20);
    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-10-20T15:00:00Z"), ZoneId.of("America/Lima"));
    private static final Slot MATH = new Slot(10L, SECCION, 2, LocalTime.of(8, 0), LocalTime.of(9, 30),
            1L, "Matemática", true);

    private final AtomicBoolean marcada = new AtomicBoolean(false);
    private final AtomicBoolean deshecha = new AtomicBoolean(false);

    @Test
    void la_docente_valida_que_se_logro_una_clase_con_sesion() {
        var service = service(Optional.of(3L), Optional.empty());

        assertThat(service.markAchieved(DOCENTE, SECCION, 10L, TUESDAY)).isEqualTo(ClassOutcome.LOGRADA);
        assertThat(marcada).isTrue();
    }

    @Test
    void no_se_valida_una_clase_que_todavia_no_se_dicta() {
        LocalDate future = TUESDAY.plusWeeks(2);
        var service = service(Optional.of(3L), Optional.empty());

        assertThatThrownBy(() -> service.markAchieved(DOCENTE, SECCION, 10L, future))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Solo se puede validar una clase que ya se dictó o se está dictando.");
        assertThat(marcada).isFalse();
    }

    @Test
    void no_se_valida_una_clase_sin_sesion() {
        var service = service(Optional.empty(), Optional.empty());

        assertThatThrownBy(() -> service.markAchieved(DOCENTE, SECCION, 10L, TUESDAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Esta clase no tiene sesión: no hay nada que validar.");
    }

    @Test
    void una_clase_aplazada_no_se_valida_ni_se_deshace_desde_aqui() {
        var service = service(Optional.of(3L), Optional.of(ClassOutcome.APLAZADA));

        assertThatThrownBy(() -> service.markAchieved(DOCENTE, SECCION, 10L, TUESDAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Esa clase ya se aplazó: su sesión pasó a otra clase.");
        assertThatThrownBy(() -> service.clearAchieved(DOCENTE, SECCION, 10L, TUESDAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Una clase aplazada no se puede deshacer desde aquí.");
        assertThat(deshecha).isFalse();
    }

    @Test
    void la_docente_puede_deshacer_la_validacion_de_lograda() {
        var service = service(Optional.of(3L), Optional.of(ClassOutcome.LOGRADA));

        service.clearAchieved(DOCENTE, SECCION, 10L, TUESDAY);

        assertThat(deshecha).isTrue();
    }

    private ClassOutcomeService service(Optional<Long> session, Optional<ClassOutcome> outcome) {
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
                return Optional.of(MATH);
            }

            @Override
            public Optional<Long> findSessionAt(Long slotId, LocalDate date) {
                return session;
            }

            @Override
            public Optional<ClassOutcome> findOutcome(Long slotId, LocalDate date) {
                return outcome;
            }
        };
        ClassOutcomePort outcomes = new ClassOutcomePort() {
            @Override
            public Optional<ClassOutcome> find(Long slotId, LocalDate date) {
                return outcome;
            }

            @Override
            public void markAchieved(Long sectionId, Slot slot, LocalDate date, Long sessionId, Long teacherId) {
                marcada.set(true);
            }

            @Override
            public boolean clearAchieved(Long slotId, LocalDate date) {
                deshecha.set(true);
                return true;
            }
        };
        return new ClassOutcomeService((teacherId, sectionId) -> {
        }, schedule, outcomes, RELOJ);
    }
}
