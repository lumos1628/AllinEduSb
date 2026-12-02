package com.allinedu.closure;

import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

public final class ClosureTestData {

    private final JdbcTemplate jdbc;

    public ClosureTestData(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long periodo(long seccionId, int numero, String estado, LocalDate inicio, LocalDate fin) {
        Long anioId = jdbc.queryForObject(
                "select anio_escolar_id from secciones where id = ?", Long.class, seccionId);
        return jdbc.queryForObject("""
                insert into periodos_evaluacion
                    (anio_escolar_id, nombre, tipo, numero, fecha_inicio, fecha_fin, estado)
                values (?, ?, 'BIMESTRE', ?, ?, ?, ?)
                returning id
                """, Long.class, anioId, "Bimestre " + numero, numero, inicio, fin, estado);
    }

    public long competencia(String codigo) {
        return jdbc.queryForObject("""
                select c.id from competencias c
                join versiones_curriculares v on v.id = c.version_curricular_id
                where c.codigo = ? and v.codigo = 'CNEB_2016'
                """, Long.class, codigo);
    }

    public long matricula(long estudianteId) {
        return jdbc.queryForObject(
                "select id from matriculas where estudiante_id = ?", Long.class, estudianteId);
    }

    public void progreso(long matriculaId, long competenciaId, long periodoId, String estado, String nivel,
                         String conclusion, String recomendacion) {
        jdbc.update("""
                insert into progreso_competencias
                    (matricula_id, competencia_id, periodo_evaluacion_id, estado, nivel_logro,
                     conclusion_descriptiva, recomendacion, registrada_at)
                values (?, ?, ?, ?, ?, ?, ?, now())
                """, matriculaId, competenciaId, periodoId, estado, nivel, conclusion, recomendacion);
    }

    public void vincularExperiencia(long experienciaId, long periodoId) {
        jdbc.update("""
                insert into experiencias_periodos (experiencia_id, periodo_evaluacion_id)
                values (?, ?)
                """, experienciaId, periodoId);
    }
}
