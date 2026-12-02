package com.allinedu.scheduling.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NextSessionsTest {

    private static final Long MATH = 1L;
    private static final Long COMM = 2L;
    private static final Long SOCIAL = 3L;
    private static final LocalDate MON = LocalDate.of(2026, 11, 16);

    private static ClassOccurrence free(Long slot, LocalDate date, Long area) {
        return new ClassOccurrence(slot, date, LocalTime.of(8, 0), area, "Curso", null);
    }

    private static ClassOccurrence booked(Long slot, LocalDate date, Long area, Long sessionId) {
        return new ClassOccurrence(slot, date, LocalTime.of(8, 0), area, "Curso",
                new ClassOccurrence.Booked(sessionId, 1L, "Sesión " + sessionId, false));
    }

    private static final Map<Long, CoursePlan> PLANS = Map.of(
            MATH, new CoursePlan(7, 6, List.of(
                    new CourseSession(50L, 5, 7, "Tiempo por puesto"),
                    new CourseSession(51L, 6, 7, "Compramos y vendemos"))),
            COMM, new CoursePlan(6, 4, List.of(new CourseSession(60L, 4, 6, "Revisamos el afiche"))),
            SOCIAL, new CoursePlan(4, 2, List.of(
                    new CourseSession(70L, 1, 4, "Qué necesitamos"),
                    new CourseSession(71L, 2, 4, "El presupuesto"))));

    private static Map<NextSessions.ClassKey, CourseSession> assign(List<ClassOccurrence> classes, LocalDate from) {
        return NextSessions.assign(classes, from, PLANS::get);
    }

    private static CourseSession at(Map<NextSessions.ClassKey, CourseSession> next, Long slot, LocalDate date) {
        return next.get(new NextSessions.ClassKey(slot, date));
    }

    @Test
    void lasClasesLibresRecibenLasSesionesPendientesDeSuCursoEnOrden() {
        var classes = List.of(free(10L, MON, MATH), free(10L, MON.plusDays(3), MATH), free(20L, MON, COMM));

        var next = assign(classes, MON);

        assertEquals(5, at(next, 10L, MON).number());
        assertEquals(6, at(next, 10L, MON.plusDays(3)).number());
        assertEquals(4, at(next, 20L, MON).number());
        assertEquals(7, at(next, 10L, MON).total());
        assertEquals("Tiempo por puesto", at(next, 10L, MON).title());
    }

    @Test
    void cuandoSeAcabanLasRedactadasSiguenLasPrevistasPorDefinir() {
        var classes = List.of(free(20L, MON, COMM), free(20L, MON.plusDays(2), COMM),
                free(20L, MON.plusDays(4), COMM));

        var next = assign(classes, MON);

        assertTrue(at(next, 20L, MON).isDefined());
        var fifth = at(next, 20L, MON.plusDays(2));
        assertEquals(5, fifth.number());
        assertEquals(6, fifth.total());
        assertFalse(fifth.isDefined(), "la prevista todavía no tiene id ni título");
        assertNull(fifth.title());
        assertEquals(6, at(next, 20L, MON.plusDays(4)).number());
    }

    @Test
    void elTotalEsLoPrevistoAunqueSoloHayaDosRedactadas() {
        var classes = List.of(free(30L, MON, SOCIAL), free(30L, MON.plusDays(2), SOCIAL),
                free(30L, MON.plusDays(4), SOCIAL), free(30L, MON.plusDays(7), SOCIAL),
                free(30L, MON.plusDays(9), SOCIAL));

        var next = assign(classes, MON);

        assertEquals(2, at(next, 30L, MON.plusDays(2)).number());
        assertEquals(4, at(next, 30L, MON.plusDays(2)).total());
        assertEquals(3, at(next, 30L, MON.plusDays(4)).number());
        assertEquals(4, at(next, 30L, MON.plusDays(7)).number());
        assertNull(at(next, 30L, MON.plusDays(9)), "pasado el total previsto no hay más sesiones");
    }

    @Test
    void unaClaseConSesionNoRecibeNiGastaUnaPendiente() {
        var classes = List.of(booked(10L, MON, MATH, 99L), free(10L, MON.plusDays(3), MATH));

        var next = assign(classes, MON);

        assertNull(at(next, 10L, MON));
        assertEquals(5, at(next, 10L, MON.plusDays(3)).number());
    }

    @Test
    void lasClasesQueYaPasaronNoRecibenSesionNiGastanUnaPendiente() {
        var classes = List.of(free(10L, MON.minusDays(4), MATH), free(10L, MON, MATH));

        var next = assign(classes, MON);

        assertNull(at(next, 10L, MON.minusDays(4)));
        assertEquals(5, at(next, 10L, MON).number());
    }

    @Test
    void unCursoSinNadaPrevistoNoRecibeSugerencias() {
        var next = NextSessions.assign(List.of(free(10L, MON, MATH)), MON,
                area -> new CoursePlan(0, 0, List.of()));

        assertTrue(next.isEmpty());
    }

    @Test
    void unaClaseConResultadoNoRecibeSugerenciaNiGastaUnaPendiente() {
        var aplazada = new ClassOccurrence(10L, MON, LocalTime.of(8, 0), MATH, "Curso", null,
                ClassOutcome.APLAZADA);
        var classes = List.of(aplazada, free(10L, MON.plusDays(3), MATH));

        var next = assign(classes, MON);

        assertNull(at(next, 10L, MON));
        assertEquals(5, at(next, 10L, MON.plusDays(3)).number());
    }
}
