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
import com.allinedu.scheduling.domain.port.out.ClassOutcomePort;
import com.allinedu.scheduling.domain.port.out.ClassSessionPort;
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

class PrepareClassServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 8L;
    private static final LocalDate TUESDAY = LocalDate.of(2026, 10, 20);
    private static final Instant AHORA = Instant.parse("2026-10-20T15:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneId.of("America/Lima"));
    private static final Slot MATH = new Slot(10L, SECCION, 2, LocalTime.of(8, 0), LocalTime.of(9, 30),
            1L, "Matemática", true);
    private static final LearningUnit UNIT = new LearningUnit(1L, 7, "Unidad", null, TUESDAY.minusDays(1),
            TUESDAY.plusDays(10), 0, 3);

    private final AtomicReference<Long> asignada = new AtomicReference<>();
    private final AtomicReference<String> tituloCreado = new AtomicReference<>();
    private final AtomicReference<Instant> editadaAt = new AtomicReference<>();

    @Test
    void si_el_bloque_ya_tiene_sesion_ese_dia_devuelve_esa() {
        var service = service(Optional.of(3L), Optional.empty(), List.of());

        assertThat(service.prepare(DOCENTE, SECCION, 10L, TUESDAY, null)).isEqualTo(3L);
        assertThat(tituloCreado.get()).isNull();
        assertThat(asignada.get()).isNull();
    }

    @Test
    void crea_una_sesion_vacia_con_titulo_del_area_y_el_dia() {
        var service = service(Optional.empty(), Optional.empty(), List.of());

        assertThat(service.prepare(DOCENTE, SECCION, 10L, TUESDAY, null)).isEqualTo(13L);
        assertThat(tituloCreado.get()).isEqualTo("Matemática del martes 20");
        assertThat(editadaAt.get()).isEqualTo(AHORA);
    }

    @Test
    void asigna_una_sesion_de_la_unidad_que_todavia_no_tiene_fecha() {
        var candidata = new UnscheduledSession(7L, 7, "Fracciones en la receta", null, "BORRADOR",
                List.of(), 0, 0);
        var service = service(Optional.empty(), Optional.empty(), List.of(candidata));

        assertThat(service.prepare(DOCENTE, SECCION, 10L, TUESDAY, 7L)).isEqualTo(7L);
        assertThat(asignada.get()).isEqualTo(7L);
    }

    @Test
    void no_asigna_una_sesion_que_ya_tiene_fecha_o_es_de_otra_area() {
        var service = service(Optional.empty(), Optional.empty(), List.of());

        assertThatThrownBy(() -> service.prepare(DOCENTE, SECCION, 10L, TUESDAY, 4L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Esa sesión ya tiene fecha o no es de esta área y unidad.");
        assertThat(asignada.get()).isNull();
    }

    @Test
    void no_se_prepara_una_clase_que_ya_se_aplazo() {
        var service = service(Optional.empty(), Optional.of(ClassOutcome.APLAZADA), List.of());

        assertThatThrownBy(() -> service.prepare(DOCENTE, SECCION, 10L, TUESDAY, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Esa clase ya se aplazó: su sesión pasó a otra clase.");
    }

    @Test
    void no_se_prepara_si_no_hay_unidad_que_cubra_la_fecha() {
        var service = new PrepareClassService((teacherId, sectionId) -> {
        }, schedule(Optional.empty(), Optional.empty()), units(Optional.empty(), List.of()), sessions(),
                outcomes(Optional.empty()), RELOJ);

        assertThatThrownBy(() -> service.prepare(DOCENTE, SECCION, 10L, TUESDAY, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No hay una unidad que cubra esa fecha. Crea o extiende la unidad primero.");
    }

    private PrepareClassService service(Optional<Long> existing, Optional<ClassOutcome> outcome,
                                        List<UnscheduledSession> candidates) {
        return new PrepareClassService((teacherId, sectionId) -> {
        }, schedule(existing, outcome), units(Optional.of(UNIT), candidates), sessions(), outcomes(outcome),
                RELOJ);
    }

    private ClassSessionPort sessions() {
        return new ClassSessionPort() {
            @Override
            public Long createForClass(Long unitId, Long areaId, Long slotId, int minutes, LocalDate date,
                                       String title, Long teacherId, Instant editedAt) {
                tituloCreado.set(title);
                PrepareClassServiceTest.this.editadaAt.set(editedAt);
                return 13L;
            }

            @Override
            public void assignToClass(Long unitId, Long areaId, Long sessionId, Long slotId, LocalDate date) {
                asignada.set(sessionId);
            }

            @Override
            public void moveSessions(List<com.allinedu.scheduling.domain.model.SessionMove> moves) {
            }
        };
    }

    private static ScheduleReadPort schedule(Optional<Long> existing, Optional<ClassOutcome> outcome) {
        return new ScheduleReadPort() {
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
                return existing;
            }

            @Override
            public Optional<ClassOutcome> findOutcome(Long slotId, LocalDate date) {
                return outcome;
            }
        };
    }

    private static UnitPlanPort units(Optional<LearningUnit> unit, List<UnscheduledSession> candidates) {
        return new UnitPlanPort() {
            @Override
            public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
                return unit;
            }

            @Override
            public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
                return unit.map(LearningUnit::id);
            }

            @Override
            public Optional<LearningUnit> unit(Long unitId) {
                return unit;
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
    }

    private static ClassOutcomePort outcomes(Optional<ClassOutcome> outcome) {
        return new ClassOutcomePort() {
            @Override
            public Optional<ClassOutcome> find(Long slotId, LocalDate date) {
                return outcome;
            }

            @Override
            public void markAchieved(Long sectionId, Slot slot, LocalDate date, Long sessionId, Long teacherId) {
            }

            @Override
            public boolean clearAchieved(Long slotId, LocalDate date) {
                return false;
            }
        };
    }
}
