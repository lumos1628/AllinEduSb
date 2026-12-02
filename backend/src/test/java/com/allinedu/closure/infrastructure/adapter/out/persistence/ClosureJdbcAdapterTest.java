package com.allinedu.closure.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.TestcontainersConfig;
import com.allinedu.closure.ClosureTestData;
import com.allinedu.closure.domain.model.AchievementLevel;
import com.allinedu.closure.domain.model.BimesterClosure;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, ClosureJdbcAdapter.class})
class ClosureJdbcAdapterTest {

    @Autowired
    ClosureJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    SchoolTestData school;
    PlanningTestData planning;
    ClosureTestData datos;
    long seccion;
    long docente;
    long periodoAnterior;
    long periodoAbierto;

    @BeforeEach
    void setUp() {
        school = new SchoolTestData(jdbc);
        planning = new PlanningTestData(jdbc, school);
        datos = new ClosureTestData(jdbc);
        docente = planning.cuenta("Rosa", "Quispe", "closure." + System.nanoTime() + "@test.allinedu");
        seccion = planning.seccion("A", "PRI-04");
        periodoAnterior = datos.periodo(seccion, 1, "CERRADO", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 5, 31));
        periodoAbierto = datos.periodo(seccion, 2, "ABIERTO", LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 8, 31));
        datos.periodo(seccion, 3, "ABIERTO", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 11, 30));
    }

    @Test
    void elige_el_periodo_abierto_de_menor_numero_y_une_las_competencias() {
        long ana = school.estudiante("Ana", "Torres", "CLOSURE-001", seccion);
        long matriculaAna = datos.matricula(ana);
        long mat = datos.competencia("MAT_CANTIDAD");
        long com = datos.competencia("COM_ESCRIBE");
        datos.progreso(matriculaAna, mat, periodoAnterior, "EVALUADA", "C", "Conclusión anterior", "Recomendación anterior");
        datos.progreso(matriculaAna, mat, periodoAbierto, "EVALUADA", "B", "Conclusión actual", "Recomendación actual");

        long planificacion = planning.planificacion(seccion, docente, "Plan " + System.nanoTime());
        long unidad = planning.unidad(planificacion, "Unidad", null, null, null,
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 8, 31));
        planning.destino(planificacion, seccion);
        planning.competencia(unidad, "COM_ESCRIBE", null, null);
        datos.vincularExperiencia(unidad, periodoAbierto);

        long beto = school.estudiante("Beto", "Rojas", "CLOSURE-002", seccion);
        school.cerrarUbicacion(beto);

        BimesterClosure closure = adapter.findOpenClosure(seccion).orElseThrow();

        assertThat(closure.period().id()).isEqualTo(periodoAbierto);
        assertThat(closure.competencies()).extracting(BimesterClosure.Competency::id)
                .containsExactlyInAnyOrder(mat, com);
        assertThat(closure.students()).extracting(BimesterClosure.StudentMarks::enrollmentId)
                .containsExactly(matriculaAna);
        var mark = closure.students().get(0).marks().get(0);
        assertThat(mark.level()).isEqualTo("B");
        assertThat(mark.previousLevel()).isEqualTo("C");
        assertThat(mark.missingConclusion()).isFalse();
        assertThat(closure.pendingConclusions()).isZero();
    }

    @Test
    void el_upsert_reemplaza_la_nota() {
        long ana = school.estudiante("Ana", "Torres", "CLOSURE-010", seccion);
        long matriculaAna = datos.matricula(ana);
        long mat = datos.competencia("MAT_CANTIDAD");
        Instant at = Instant.parse("2026-10-20T15:00:00Z");

        adapter.saveMark(matriculaAna, mat, periodoAbierto, AchievementLevel.B, "Conclusión", "Recomendación",
                docente, at);
        adapter.saveMark(matriculaAna, mat, periodoAbierto, AchievementLevel.A, null, null, docente, at);

        assertThat(jdbc.queryForObject("""
                select count(*) from progreso_competencias
                where matricula_id = ? and competencia_id = ? and periodo_evaluacion_id = ?
                """, Long.class, matriculaAna, mat, periodoAbierto)).isEqualTo(1);
        assertThat(jdbc.queryForObject("""
                select nivel_logro from progreso_competencias
                where matricula_id = ? and competencia_id = ? and periodo_evaluacion_id = ?
                """, String.class, matriculaAna, mat, periodoAbierto)).isEqualTo("A");
    }

    @Test
    void el_trigger_rechaza_un_b_sin_conclusion_si_alguien_salta_el_dominio() {
        long ana = school.estudiante("Ana", "Torres", "CLOSURE-020", seccion);
        long matriculaAna = datos.matricula(ana);
        long mat = datos.competencia("MAT_CANTIDAD");

        assertThatThrownBy(() -> jdbc.update("""
                insert into progreso_competencias
                    (matricula_id, competencia_id, periodo_evaluacion_id, estado, nivel_logro,
                     conclusion_descriptiva, recomendacion, registrada_at)
                values (?, ?, ?, 'EVALUADA', 'B', null, 'Recomendación', now())
                """, matriculaAna, mat, periodoAbierto))
                .isInstanceOf(DataAccessException.class);
    }
}
