package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.Curriculum;
import com.allinedu.planning.domain.model.UnitDocument;
import java.sql.Array;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;

final class UnitDocumentRows {

    private UnitDocumentRows() {
    }

    static Optional<UnitDocument> find(JdbcClient jdbc, Long unitId, CurriculumCatalog catalog) {
        record Head(Long id, String title, LocalDate start, LocalDate end, String situation, String question,
                    String purpose, Long institutionId, Long yearId, String institution, String ugel,
                    Long gradeId, String grade, Long cycleId, Long levelId, String level) {
        }
        Optional<Head> head = jdbc.sql("""
                        SELECT e.id, e.titulo, e.fecha_inicio, e.fecha_fin, e.situacion_significativa,
                               e.pregunta_orientadora, e.proposito, pa.institucion_id, pa.anio_escolar_id,
                               ie.nombre AS institucion, ie.ugel,
                               g.id::bigint AS grado_id, g.nombre AS grado, g.ciclo_id::bigint AS ciclo_id,
                               n.id::bigint AS nivel_id, n.nombre AS nivel
                        FROM public.experiencias_aprendizaje e
                        JOIN public.planificaciones_anuales pa ON pa.id = e.planificacion_anual_id
                        JOIN public.instituciones_educativas ie ON ie.id = pa.institucion_id
                        LEFT JOIN LATERAL (
                            SELECT COALESCE(dp.grado_id, sec.grado_id) AS grado_id
                            FROM public.destinos_planificacion dp
                            LEFT JOIN public.secciones sec ON sec.id = dp.seccion_id
                            WHERE dp.planificacion_anual_id = e.planificacion_anual_id
                            ORDER BY dp.id LIMIT 1) d ON true
                        LEFT JOIN public.grados_educativos g ON g.id = d.grado_id
                        LEFT JOIN public.niveles_educativos n ON n.id = g.nivel_id
                        WHERE e.id = :unit
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new Head(rs.getLong("id"), rs.getString("titulo"),
                        rs.getObject("fecha_inicio", LocalDate.class),
                        rs.getObject("fecha_fin", LocalDate.class),
                        rs.getString("situacion_significativa"), rs.getString("pregunta_orientadora"),
                        rs.getString("proposito"), rs.getLong("institucion_id"), rs.getLong("anio_escolar_id"),
                        rs.getString("institucion"), rs.getString("ugel"),
                        rs.getObject("grado_id", Long.class), rs.getString("grado"),
                        rs.getObject("ciclo_id", Long.class), rs.getObject("nivel_id", Long.class),
                        rs.getString("nivel")))
                .optional();
        if (head.isEmpty()) {
            return Optional.empty();
        }
        Head h = head.get();
        long grade = h.gradeId() == null ? -1 : h.gradeId();
        long cycle = h.cycleId() == null ? -1 : h.cycleId();
        long level = h.levelId() == null ? -1 : h.levelId();

        var sections = jdbc.sql("""
                        SELECT DISTINCT sec.nombre
                        FROM public.experiencias_aprendizaje e
                        JOIN public.destinos_planificacion dp
                             ON dp.planificacion_anual_id = e.planificacion_anual_id
                        JOIN public.secciones sec ON sec.id = dp.seccion_id
                        WHERE e.id = :unit
                        ORDER BY sec.nombre
                        """)
                .param("unit", unitId).query(String.class).list();

        var teachers = jdbc.sql("""
                        SELECT DISTINCT p.nombres || ' ' || p.apellidos AS nombre
                        FROM public.experiencias_aprendizaje e
                        JOIN public.destinos_planificacion dp
                             ON dp.planificacion_anual_id = e.planificacion_anual_id
                        JOIN public.asignaciones_docentes ad
                             ON ad.seccion_id = dp.seccion_id AND ad.es_tutor AND ad.vigente_hasta IS NULL
                        JOIN public.cuentas_usuario cu ON cu.id = ad.cuenta_usuario_id AND cu.estado = 'ACTIVA'
                        JOIN public.personas p ON p.id = cu.persona_id
                        WHERE e.id = :unit
                        ORDER BY 1
                        """)
                .param("unit", unitId).query(String.class).list();

        record Staff(String role, String name) {
        }
        var staff = jdbc.sql("""
                        SELECT r.codigo, p.nombres || ' ' || p.apellidos AS nombre
                        FROM public.asignaciones_roles ar
                        JOIN public.roles r ON r.id = ar.rol_id AND r.codigo IN ('DIRECTOR', 'SUBDIRECTOR')
                        JOIN public.cuentas_usuario cu ON cu.id = ar.cuenta_usuario_id AND cu.estado = 'ACTIVA'
                        JOIN public.personas p ON p.id = cu.persona_id
                        WHERE ar.institucion_id = :institution
                          AND (ar.anio_escolar_id IS NULL OR ar.anio_escolar_id = :year)
                          AND (ar.nivel_educativo_id IS NULL OR ar.nivel_educativo_id = :level)
                          AND (ar.vigente_hasta IS NULL OR ar.vigente_hasta >= CURRENT_DATE)
                        ORDER BY p.apellidos, p.nombres
                        """)
                .param("institution", h.institutionId()).param("year", h.yearId()).param("level", level)
                .query((rs, i) -> new Staff(rs.getString("codigo"), rs.getString("nombre")))
                .list();

        var info = new UnitDocument.Info(h.ugel(), h.institution(), h.level(), h.grade(), sections,
                staff.stream().filter(s -> "DIRECTOR".equals(s.role())).map(Staff::name).toList(),
                staff.stream().filter(s -> "SUBDIRECTOR".equals(s.role())).map(Staff::name).toList(),
                teachers);

        var approaches = jdbc.sql("""
                        SELECT et.nombre, ee.valores, ee.actitudes
                        FROM public.experiencias_enfoques ee
                        JOIN public.enfoques_transversales et ON et.id = ee.enfoque_id
                        WHERE ee.experiencia_id = :unit
                        ORDER BY et.id
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new UnitDocument.Approach(rs.getString("nombre"),
                        lines(rs.getString("valores")), lines(rs.getString("actitudes"))))
                .list();

        record Use(Long competencyId, String name, String type) {
        }
        var instruments = jdbc.sql("""
                        SELECT DISTINCT ce.competencia_id, i.id, i.nombre, i.tipo
                        FROM public.instrumentos_evaluacion i
                        JOIN public.criterios_instrumento ci ON ci.instrumento_id = i.id
                        JOIN public.criterios_evaluacion ce ON ce.id = ci.criterio_id
                        WHERE i.experiencia_id = :unit
                        ORDER BY ce.competencia_id, i.id
                        """)
                .param("unit", unitId)
                .query((rs, i) -> new Use(rs.getLong("competencia_id"), rs.getString("nombre"), rs.getString("tipo")))
                .list();

        record Row(String area, UnitDocument.Competency competency) {
        }
        var rows = jdbc.sql("""
                        SELECT c.id, c.nombre, ec.proposito_especifico, ec.evidencia, a.nombre AS area,
                               ARRAY(SELECT ce.descripcion FROM public.criterios_evaluacion ce
                                     WHERE ce.experiencia_id = :unit AND ce.competencia_id = c.id
                                     ORDER BY ce.orden) AS criterios
                        FROM public.experiencias_competencias ec
                        JOIN public.competencias c ON c.id = ec.competencia_id
                        LEFT JOIN LATERAL (
                            SELECT ar.id, ar.nombre FROM public.competencias_areas ca
                            JOIN public.areas_curriculares ar ON ar.id = ca.area_curricular_id
                            WHERE ca.competencia_id = c.id
                            ORDER BY ar.id LIMIT 1) a ON true
                        WHERE ec.experiencia_id = :unit
                        ORDER BY a.id NULLS LAST, c.id
                        """)
                .param("unit", unitId)
                .query((rs, i) -> {
                    long id = rs.getLong("id");
                    Curriculum curriculum = catalog.forCompetency(id, cycle, grade);
                    return new Row(rs.getString("area"), new UnitDocument.Competency(id, rs.getString("nombre"),
                            rs.getString("proposito_especifico"), curriculum.standard(), curriculum.capacities(),
                            curriculum.performances(), strings(rs.getArray("criterios")), rs.getString("evidencia"),
                            instruments.stream().filter(u -> u.competencyId() == id)
                                    .map(u -> new UnitDocument.Instrument(u.name(), u.type())).toList()));
                })
                .list();

        Map<String, List<UnitDocument.Competency>> byArea = new LinkedHashMap<>();
        rows.forEach(r -> byArea.computeIfAbsent(r.area(), k -> new ArrayList<>()).add(r.competency()));
        var areas = byArea.entrySet().stream()
                .map(e -> new UnitDocument.Area(e.getKey(), List.copyOf(e.getValue())))
                .toList();

        return Optional.of(new UnitDocument(h.id(), h.title(), h.start(), h.end(), info, h.situation(),
                h.question(), h.purpose(), approaches, areas));
    }

    private static List<String> lines(String text) {
        return text == null ? List.of()
                : text.lines().map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    private static List<String> strings(Array array) throws SQLException {
        return SqlArrays.strings(array);
    }
}
