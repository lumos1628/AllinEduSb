package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.CoursePlan;
import com.allinedu.planning.domain.model.CourseSession;
import com.allinedu.planning.domain.model.LearningUnit;
import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.port.out.UnitCalendarRepositoryPort;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class UnitCalendarJdbcAdapter implements UnitCalendarRepositoryPort {

    private final JdbcClient jdbc;

    UnitCalendarJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LearningUnit> currentOrNextUnit(Long sectionId, LocalDate date) {
        return jdbc.sql("""
                        SELECT e.id, e.numero_orden, e.titulo, e.situacion_significativa, e.fecha_inicio, e.fecha_fin,
                               count(s.id) FILTER (WHERE s.estado = 'PUBLICADA') AS aprobadas,
                               count(s.id) AS total
                        FROM public.experiencias_aprendizaje e
                        JOIN public.destinos_planificacion dp
                             ON dp.planificacion_anual_id = e.planificacion_anual_id
                        LEFT JOIN public.sesiones_planificadas s ON s.experiencia_id = e.id
                        WHERE dp.seccion_id = :section
                          AND e.estado NOT IN ('ARCHIVADA', 'FINALIZADA')
                          AND e.fecha_fin >= :date
                        GROUP BY e.id
                        ORDER BY e.fecha_inicio
                        LIMIT 1
                        """)
                .param("section", sectionId)
                .param("date", date)
                .query((rs, i) -> new LearningUnit(
                        rs.getLong("id"),
                        rs.getInt("numero_orden"),
                        rs.getString("titulo"),
                        rs.getString("situacion_significativa"),
                        rs.getObject("fecha_inicio", LocalDate.class),
                        rs.getObject("fecha_fin", LocalDate.class),
                        rs.getInt("aprobadas"),
                        rs.getInt("total")))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> unitCovering(Long sectionId, LocalDate date) {
        return jdbc.sql("""
                        SELECT e.id FROM public.experiencias_aprendizaje e
                        JOIN public.destinos_planificacion dp
                             ON dp.planificacion_anual_id = e.planificacion_anual_id
                        WHERE dp.seccion_id = :section AND e.estado NOT IN ('ARCHIVADA')
                          AND :date BETWEEN e.fecha_inicio AND e.fecha_fin
                        ORDER BY e.fecha_inicio DESC
                        LIMIT 1
                        """)
                .param("section", sectionId)
                .param("date", date)
                .query(Long.class)
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LearningUnit> unit(Long unitId) {
        return jdbc.sql("""
                        SELECT e.id, e.numero_orden, e.titulo, e.situacion_significativa, e.fecha_inicio, e.fecha_fin,
                               count(s.id) FILTER (WHERE s.estado = 'PUBLICADA') AS aprobadas,
                               count(s.id) AS total
                        FROM public.experiencias_aprendizaje e
                        LEFT JOIN public.sesiones_planificadas s ON s.experiencia_id = e.id
                        WHERE e.id = :unit
                        GROUP BY e.id
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new LearningUnit(
                        rs.getLong("id"),
                        rs.getInt("numero_orden"),
                        rs.getString("titulo"),
                        rs.getString("situacion_significativa"),
                        rs.getObject("fecha_inicio", LocalDate.class),
                        rs.getObject("fecha_fin", LocalDate.class),
                        rs.getInt("aprobadas"),
                        rs.getInt("total")))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UnitDetail.SessionSummary> unscheduledSessions(Long unitId, Long areaId) {
        return jdbc.sql("""
                        SELECT s.id, s.numero_orden, s.titulo, s.proposito, s.estado,
                               ARRAY(SELECT c.nombre FROM public.sesiones_competencias sc
                                     JOIN public.competencias c ON c.id = sc.competencia_id
                                     WHERE sc.sesion_id = s.id ORDER BY c.nombre) AS competencias,
                               (SELECT count(*) FROM public.actividades_sesion a WHERE a.sesion_id = s.id) AS actividades
                        FROM public.sesiones_planificadas s
                        WHERE s.experiencia_id = :unit AND s.fecha IS NULL AND s.estado <> 'ARCHIVADA'
                          AND EXISTS (SELECT 1 FROM public.sesiones_competencias sc
                                      JOIN public.competencias_areas ca ON ca.competencia_id = sc.competencia_id
                                      WHERE sc.sesion_id = s.id AND ca.area_curricular_id = :area)
                        ORDER BY s.numero_orden
                        """)
                .param("unit", unitId)
                .param("area", areaId)
                .query((rs, i) -> new UnitDetail.SessionSummary(
                        rs.getLong("id"), rs.getInt("numero_orden"), rs.getString("titulo"),
                        rs.getString("proposito"), rs.getString("estado"),
                        SqlArrays.strings(rs.getArray("competencias")), rs.getInt("actividades"), 0))
                .list();
    }

    @Override
    @Transactional(readOnly = true)
    public CoursePlan coursePlan(Long unitId, Long areaId, int plannedClasses) {
        record Row(Long id, String title, int number, boolean dated) {
        }
        var rows = jdbc.sql("""
                        SELECT s.id, s.titulo, s.fecha IS NOT NULL AS con_fecha,
                               row_number() OVER (ORDER BY s.numero_orden) AS numero
                        FROM public.sesiones_planificadas s
                        WHERE s.experiencia_id = :unit AND s.estado <> 'ARCHIVADA'
                          AND EXISTS (SELECT 1 FROM public.sesiones_competencias sc
                                      JOIN public.competencias_areas ca ON ca.competencia_id = sc.competencia_id
                                      WHERE sc.sesion_id = s.id AND ca.area_curricular_id = :area)
                        ORDER BY numero
                        """)
                .param("unit", unitId)
                .param("area", areaId)
                .query((rs, i) -> new Row(rs.getLong("id"), rs.getString("titulo"), rs.getInt("numero"),
                        rs.getBoolean("con_fecha")))
                .list();
        int total = Math.max(plannedClasses, rows.size());
        var pending = rows.stream()
                .filter(row -> !row.dated())
                .map(row -> new CourseSession(row.id(), row.number(), total, row.title()))
                .toList();
        return new CoursePlan(total, rows.size(), pending);
    }
}
