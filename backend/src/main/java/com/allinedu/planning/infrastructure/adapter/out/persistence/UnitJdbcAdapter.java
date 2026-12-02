package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;
import com.allinedu.planning.domain.port.out.UnitRepositoryPort;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class UnitJdbcAdapter implements UnitRepositoryPort {

    private final JdbcClient jdbc;
    private final CurriculumCatalog curriculum;

    UnitJdbcAdapter(JdbcClient jdbc, CurriculumCatalog curriculum) {
        this.jdbc = jdbc;
        this.curriculum = curriculum;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findUnitSectionIds(Long unitId) {
        return jdbc.sql("""
                        SELECT DISTINCT dp.seccion_id
                        FROM public.experiencias_aprendizaje e
                        JOIN public.destinos_planificacion dp
                             ON dp.planificacion_anual_id = e.planificacion_anual_id
                        WHERE e.id = :unit
                          AND dp.seccion_id IS NOT NULL
                        """)
                .param("unit", unitId)
                .query(Long.class)
                .list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UnitDetail> findUnit(Long unitId) {
        var competencies = jdbc.sql("""
                        SELECT c.id, c.nombre, ec.proposito_especifico
                        FROM public.experiencias_competencias ec
                        JOIN public.competencias c ON c.id = ec.competencia_id
                        WHERE ec.experiencia_id = :unit
                        ORDER BY c.nombre
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new UnitDetail.Competency(
                        rs.getLong("id"), rs.getString("nombre"), rs.getString("proposito_especifico")))
                .list();

        var sessions = jdbc.sql("""
                        SELECT s.id, s.numero_orden, s.titulo, s.proposito, s.estado,
                               ARRAY(SELECT c.nombre FROM public.sesiones_competencias sc
                                     JOIN public.competencias c ON c.id = sc.competencia_id
                                     WHERE sc.sesion_id = s.id ORDER BY c.nombre) AS competencias,
                               (SELECT count(*) FROM public.actividades_sesion a WHERE a.sesion_id = s.id) AS actividades,
                               (SELECT count(*) FROM public.nudos_sesion n
                                WHERE n.sesion_id = s.id AND n.estado = 'PENDIENTE'
                                  AND n.generacion_id = (SELECT max(g.id) FROM public.generaciones_sesion g
                                                         WHERE g.sesion_id = s.id)) AS nudos
                        FROM public.sesiones_planificadas s
                        WHERE s.experiencia_id = :unit AND s.estado <> 'ARCHIVADA'
                        ORDER BY s.numero_orden
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new UnitDetail.SessionSummary(
                        rs.getLong("id"), rs.getInt("numero_orden"), rs.getString("titulo"),
                        rs.getString("proposito"), rs.getString("estado"),
                        SqlArrays.strings(rs.getArray("competencias")), rs.getInt("actividades"),
                        rs.getInt("nudos")))
                .list();

        return jdbc.sql("""
                        SELECT id, titulo, situacion_significativa, proposito, fecha_inicio, fecha_fin
                        FROM public.experiencias_aprendizaje WHERE id = :unit
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new UnitDetail(
                        rs.getLong("id"), rs.getString("titulo"), rs.getString("situacion_significativa"),
                        rs.getString("proposito"),
                        rs.getObject("fecha_inicio", LocalDate.class),
                        rs.getObject("fecha_fin", LocalDate.class),
                        competencies, sessions))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UnitDocument> findUnitDocument(Long unitId) {
        return UnitDocumentRows.find(jdbc, unitId, curriculum);
    }
}
