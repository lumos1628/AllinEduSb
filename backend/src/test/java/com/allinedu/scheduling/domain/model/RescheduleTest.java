package com.allinedu.scheduling.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class RescheduleTest {

    private static final Long UNIT = 1L;
    private static final Long MATH = 1L;
    private static final Long COMM = 2L;
    // Matemática martes y jueves (bloques 10 y 11); Comunicación los martes (bloque 20).
    private static final LocalDate TUE = LocalDate.of(2026, 11, 17);

    private static ClassOccurrence math(int week, boolean thursday, Long sessionId) {
        LocalDate date = TUE.plusWeeks(week).plusDays(thursday ? 2 : 0);
        var booked = sessionId == null ? null : new ClassOccurrence.Booked(sessionId, UNIT, "Sesión " + sessionId, false);
        return new ClassOccurrence(thursday ? 11L : 10L, date, LocalTime.of(8, 0), MATH, "Matemática", booked);
    }

    private static ClassOccurrence comm(int week, Long sessionId) {
        var booked = sessionId == null ? null : new ClassOccurrence.Booked(sessionId, UNIT, "Sesión " + sessionId, false);
        return new ClassOccurrence(20L, TUE.plusWeeks(week), LocalTime.of(10, 0), COMM, "Comunicación", booked);
    }

    private static Predicate<ClassOccurrence> at(ClassOccurrence c) {
        return o -> o.sameClassAs(c);
    }

    @Test
    void laSesionNoLogradaPasaALaSiguienteClaseYLasDemasSeCorren() {
        var classes = List.of(math(0, false, 101L), math(0, true, 102L), math(1, false, 103L), math(1, true, null));

        var plan = Reschedule.propose(classes, at(classes.get(0)), UNIT, Set.of());

        assertEquals(3, plan.moves().size());
        assertTrue(plan.overflow().isEmpty());
        assertEquals(101L, plan.moves().get(0).from().session().id());
        assertTrue(plan.moves().get(0).to().sameClassAs(classes.get(1)));
        assertEquals(103L, plan.moves().get(2).from().session().id());
        assertTrue(plan.moves().get(2).to().sameClassAs(classes.get(3)));
    }

    @Test
    void unHuecoLibreAbsorbeElEmpujeYLoQueSigueNoSeMueve() {
        var classes = List.of(math(0, false, 101L), math(0, true, null), math(1, false, 103L));

        var plan = Reschedule.propose(classes, at(classes.get(0)), UNIT, Set.of());

        assertEquals(1, plan.moves().size());
        assertTrue(plan.moves().get(0).to().sameClassAs(classes.get(1)));
    }

    @Test
    void loQueNoCabeAntesDelFinDeLaUnidadSeMuestraSinDecidirPorLaDocente() {
        var classes = List.of(math(0, false, 101L), math(0, true, 102L));

        var plan = Reschedule.propose(classes, at(classes.get(0)), UNIT, Set.of());

        assertEquals(1, plan.overflow().size());
        assertEquals(102L, plan.overflow().get(0).from().session().id());
        assertNull(plan.overflow().get(0).to());
    }

    @Test
    void siLaDocenteDejaUnaSinFechaLasDemasCaben() {
        var classes = List.of(math(0, false, 101L), math(0, true, 102L), math(1, false, 103L));

        var plan = Reschedule.propose(classes, at(classes.get(0)), UNIT, Set.of(102L));

        assertTrue(plan.overflow().isEmpty());
        var outcomes = new ArrayList<Reschedule.Outcome>();
        plan.moves().forEach(m -> outcomes.add(m.outcome()));
        assertEquals(List.of(Reschedule.Outcome.SE_CORRE, Reschedule.Outcome.SIN_FECHA), outcomes);
        assertTrue(plan.moves().get(0).to().sameClassAs(classes.get(1)));
    }

    @Test
    void unaActividadDeTodoElDiaCorreCadaCursoPorSeparado() {
        var classes = List.of(math(0, false, 101L), comm(0, 201L), math(0, true, null), comm(1, null));
        Predicate<ClassOccurrence> wholeDay = c -> c.date().equals(TUE);

        var plan = Reschedule.propose(classes, wholeDay, UNIT, Set.of());

        assertEquals(2, plan.moves().size());
        assertEquals("Matemática", plan.moves().get(0).to().area());
        assertEquals("Comunicación", plan.moves().get(1).to().area());
    }

    @Test
    void lasSesionesDeOtraUnidadNoSeTocanNiSeOcupanSusClases() {
        var other = new ClassOccurrence(11L, TUE.plusDays(2), LocalTime.of(8, 0), MATH, "Matemática",
                new ClassOccurrence.Booked(900L, 9L, "Otra unidad", true));
        var classes = List.of(math(0, false, 101L), other, math(1, false, null));

        var plan = Reschedule.propose(classes, at(classes.get(0)), UNIT, Set.of());

        assertEquals(1, plan.moves().size());
        assertTrue(plan.moves().get(0).to().sameClassAs(classes.get(2)));
    }

    @Test
    void unaClaseQueYaTieneResultadoNoRecibeSesiones() {
        var aplazada = new ClassOccurrence(11L, TUE.plusDays(2), LocalTime.of(8, 0), MATH, "Matemática", null,
                ClassOutcome.APLAZADA);
        var classes = List.of(math(0, false, 101L), aplazada, math(1, false, null));

        var plan = Reschedule.propose(classes, at(classes.get(0)), UNIT, Set.of());

        assertEquals(1, plan.moves().size());
        assertTrue(plan.moves().get(0).to().sameClassAs(classes.get(2)), "salta la clase ya aplazada");
    }
}
