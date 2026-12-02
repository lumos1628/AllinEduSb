package com.allinedu.scheduling;

import com.allinedu.planning.PlanningTestData;
import com.allinedu.school.SchoolTestData;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.jdbc.core.JdbcTemplate;

public final class SchedulingTestData {

    private final JdbcTemplate jdbc;
    private final SchoolTestData school;
    private final PlanningTestData planning;

    public SchedulingTestData(JdbcTemplate jdbc, SchoolTestData school, PlanningTestData planning) {
        this.jdbc = jdbc;
        this.school = school;
        this.planning = planning;
    }

    public SchoolTestData school() {
        return school;
    }

    public PlanningTestData planning() {
        return planning;
    }

    public long oferta(long seccionId, String areaCodigo) {
        Long areaId = jdbc.queryForObject(
                "select id from areas_curriculares where codigo = ?", Long.class, areaCodigo);
        return jdbc.queryForObject("""
                insert into ofertas_curriculares (seccion_id, area_curricular_id)
                values (?, ?)
                returning id
                """, Long.class, seccionId, areaId);
    }

    public void asignacionArea(long ofertaId, long cuentaId) {
        jdbc.update("""
                insert into asignaciones_docentes_areas (oferta_curricular_id, cuenta_usuario_id)
                values (?, ?)
                """, ofertaId, cuentaId);
    }

    public long bloque(long seccionId, long ofertaId, int diaSemana, LocalTime inicio, LocalTime fin) {
        return jdbc.queryForObject("""
                insert into horarios_seccion
                    (seccion_id, oferta_curricular_id, dia_semana, hora_inicio, hora_fin, vigente_desde)
                values (?, ?, ?, ?, ?, date '2026-01-01')
                returning id
                """, Long.class, seccionId, ofertaId, diaSemana, inicio, fin);
    }

    public void planificarSesion(long sesionId, long bloqueId, LocalDate fecha) {
        jdbc.update("update sesiones_planificadas set horario_id = ?, fecha = ? where id = ?",
                bloqueId, fecha, sesionId);
    }

    public void evento(long seccionId, String tipo, LocalDate inicio, LocalDate fin) {
        Long anioId = jdbc.queryForObject(
                "select anio_escolar_id from secciones where id = ?", Long.class, seccionId);
        jdbc.update("""
                insert into eventos_calendario (anio_escolar_id, nombre, tipo, fecha_inicio, fecha_fin)
                values (?, ?, ?, ?, ?)
                """, anioId, tipo, tipo, inicio, fin);
    }

    public void resultado(long seccionId, long docenteId, long sesionId, long bloqueId, LocalDate fecha,
                          String estado) {
        jdbc.update("""
                insert into ejecuciones_sesion
                    (sesion_planificada_id, seccion_id, cuenta_docente_id, fecha, estado, horario_id)
                values (?, ?, ?, ?, ?, ?)
                """, sesionId, seccionId, docenteId, fecha, estado, bloqueId);
    }
}
