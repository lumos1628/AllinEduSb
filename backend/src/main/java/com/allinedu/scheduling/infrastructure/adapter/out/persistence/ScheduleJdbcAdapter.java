package com.allinedu.scheduling.infrastructure.adapter.out.persistence;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.ScheduleBlock;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lectura del horario: es dueño de horarios_seccion, ofertas/asignaciones de área, eventos_calendario
 * y ejecuciones_sesion. Los JOIN con sesiones_planificadas son solo modelo de lectura del horario.
 */
@Component
class ScheduleJdbcAdapter implements ScheduleReadPort {

    private final JdbcClient jdbc;

    ScheduleJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScheduleBlock> findSchedule(Long sectionId, Long teacherId, LocalDate date) {
        return jdbc.sql("""
                        SELECT h.id, h.dia_semana, h.hora_inicio, h.hora_fin, a.nombre AS area,
                               EXISTS (SELECT 1 FROM public.asignaciones_docentes_areas ada
                                       WHERE ada.oferta_curricular_id = h.oferta_curricular_id
                                         AND ada.cuenta_usuario_id = :teacher
                                         AND ada.vigente_hasta IS NULL) AS mine,
                               sp.id IS NOT NULL AS asignada,
                               ej.estado AS resultado,
                               (SELECT max(x.fecha) FROM public.ejecuciones_sesion x
                                WHERE x.sesion_planificada_id = sp.id AND x.estado = 'REPROGRAMADA'
                                  AND x.fecha < date_trunc('week', CAST(:date AS date))::date + (h.dia_semana - 1)
                               ) AS aplazada_desde,
                               rs.id AS sesion_id, rs.experiencia_id, rs.titulo, rs.estado,
                               CAST(NULLIF((SELECT count(*) FROM public.sesiones_planificadas s2
                                       WHERE s2.experiencia_id = rs.experiencia_id
                                         AND s2.estado <> 'ARCHIVADA'
                                         AND s2.numero_orden <= rs.numero_orden
                                         AND (s2.id = rs.id OR EXISTS (
                                                SELECT 1 FROM public.sesiones_competencias sc
                                                JOIN public.competencias_areas ca ON ca.competencia_id = sc.competencia_id
                                                WHERE sc.sesion_id = s2.id AND ca.area_curricular_id = a.id))), 0) AS integer) AS numero_area,
                               CAST(NULLIF((SELECT count(*) FROM public.sesiones_planificadas s3
                                            WHERE s3.experiencia_id = rs.experiencia_id
                                              AND s3.estado <> 'ARCHIVADA'
                                              AND (s3.id = rs.id OR EXISTS (
                                                     SELECT 1 FROM public.sesiones_competencias sc3
                                                     JOIN public.competencias_areas ca3 ON ca3.competencia_id = sc3.competencia_id
                                                     WHERE sc3.sesion_id = s3.id AND ca3.area_curricular_id = a.id))), 0) AS integer) AS total_area,
                               (SELECT count(*) FROM public.actividades_sesion ac WHERE ac.sesion_id = rs.id) AS actividades
                        FROM public.horarios_seccion h
                        JOIN public.ofertas_curriculares oc ON oc.id = h.oferta_curricular_id
                        JOIN public.areas_curriculares a ON a.id = oc.area_curricular_id
                        LEFT JOIN public.sesiones_planificadas sp
                               ON sp.horario_id = h.id
                              AND sp.fecha = date_trunc('week', CAST(:date AS date))::date + (h.dia_semana - 1)
                        LEFT JOIN public.ejecuciones_sesion ej
                               ON ej.horario_id = h.id
                              AND ej.fecha = date_trunc('week', CAST(:date AS date))::date + (h.dia_semana - 1)
                        LEFT JOIN public.sesiones_planificadas rs
                               ON rs.id = COALESCE(sp.id, CASE WHEN ej.estado = 'REPROGRAMADA'
                                                               THEN ej.sesion_planificada_id END)
                        WHERE h.seccion_id = :section
                          AND h.vigente_desde <= :date
                          AND (h.vigente_hasta IS NULL OR h.vigente_hasta >= :date)
                        ORDER BY h.dia_semana, h.hora_inicio
                        """)
                .param("section", sectionId)
                .param("teacher", teacherId)
                .param("date", date)
                .query((rs, i) -> {
                    Long sessionId = rs.getObject("sesion_id", Long.class);
                    var shown = sessionId == null ? null : new ScheduleBlock.ScheduledSession(sessionId,
                            rs.getObject("experiencia_id", Long.class), rs.getObject("numero_area", Integer.class),
                            rs.getObject("total_area", Integer.class), rs.getString("titulo"),
                            rs.getString("estado"), rs.getInt("actividades"));
                    boolean assigned = rs.getBoolean("asignada");
                    ClassOutcome outcome = outcomeOf(rs.getString("resultado"));
                    return new ScheduleBlock(rs.getLong("id"), rs.getInt("dia_semana"),
                            rs.getTime("hora_inicio").toLocalTime(), rs.getTime("hora_fin").toLocalTime(),
                            rs.getString("area"), rs.getBoolean("mine"), assigned ? shown : null, outcome,
                            !assigned && outcome == ClassOutcome.APLAZADA ? shown : null,
                            assigned ? rs.getObject("aplazada_desde", LocalDate.class) : null);
                })
                .list();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        SELECT h.id, d.dia::date AS fecha, h.hora_inicio, a.id AS area_id, a.nombre AS area,
                               sp.id AS sesion_id, sp.experiencia_id, sp.titulo, sp.estado,
                               ej.estado AS resultado
                        FROM public.horarios_seccion h
                        JOIN public.secciones s ON s.id = h.seccion_id
                        JOIN public.ofertas_curriculares oc ON oc.id = h.oferta_curricular_id
                        JOIN public.areas_curriculares a ON a.id = oc.area_curricular_id
                        CROSS JOIN generate_series(CAST(:from AS date), CAST(:to AS date), interval '1 day') AS d(dia)
                        LEFT JOIN public.sesiones_planificadas sp ON sp.horario_id = h.id AND sp.fecha = d.dia::date
                        LEFT JOIN public.ejecuciones_sesion ej ON ej.horario_id = h.id AND ej.fecha = d.dia::date
                        WHERE h.seccion_id = :section
                          AND EXTRACT(ISODOW FROM d.dia) = h.dia_semana
                          AND h.vigente_desde <= d.dia::date
                          AND (h.vigente_hasta IS NULL OR h.vigente_hasta >= d.dia::date)
                          AND EXISTS (SELECT 1 FROM public.asignaciones_docentes_areas ada
                                      WHERE ada.oferta_curricular_id = h.oferta_curricular_id
                                        AND ada.cuenta_usuario_id = :teacher
                                        AND ada.vigente_hasta IS NULL)
                          AND NOT EXISTS (SELECT 1 FROM public.eventos_calendario ev
                                          WHERE ev.anio_escolar_id = s.anio_escolar_id
                                            AND ev.tipo IN ('GESTION', 'VACACIONES', 'FERIADO', 'SUSPENSION')
                                            AND d.dia::date BETWEEN ev.fecha_inicio AND ev.fecha_fin)
                        ORDER BY fecha, h.hora_inicio, h.id
                        """)
                .param("section", sectionId)
                .param("teacher", teacherId)
                .param("from", from)
                .param("to", to)
                .query((rs, i) -> {
                    Long sessionId = rs.getObject("sesion_id", Long.class);
                    var session = sessionId == null ? null : new ClassOccurrence.Booked(sessionId,
                            rs.getObject("experiencia_id", Long.class), rs.getString("titulo"),
                            "PUBLICADA".equals(rs.getString("estado")));
                    return new ClassOccurrence(rs.getLong("id"), rs.getObject("fecha", LocalDate.class),
                            rs.getTime("hora_inicio").toLocalTime(), rs.getLong("area_id"), rs.getString("area"),
                            session, outcomeOf(rs.getString("resultado")));
                })
                .list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Slot> findSlot(Long slotId, Long sectionId, Long teacherId) {
        return jdbc.sql("""
                        SELECT h.id, h.seccion_id, h.dia_semana, h.hora_inicio, h.hora_fin, a.id AS area_id, a.nombre,
                               EXISTS (SELECT 1 FROM public.asignaciones_docentes_areas ada
                                       WHERE ada.oferta_curricular_id = h.oferta_curricular_id
                                         AND ada.cuenta_usuario_id = :teacher
                                         AND ada.vigente_hasta IS NULL) AS mine
                        FROM public.horarios_seccion h
                        JOIN public.ofertas_curriculares oc ON oc.id = h.oferta_curricular_id
                        JOIN public.areas_curriculares a ON a.id = oc.area_curricular_id
                        WHERE h.id = :slot AND h.seccion_id = :section
                        """)
                .param("slot", slotId)
                .param("section", sectionId)
                .param("teacher", teacherId)
                .query((rs, i) -> new Slot(rs.getLong("id"), rs.getLong("seccion_id"), rs.getInt("dia_semana"),
                        rs.getTime("hora_inicio").toLocalTime(), rs.getTime("hora_fin").toLocalTime(),
                        rs.getLong("area_id"), rs.getString("nombre"), rs.getBoolean("mine")))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findSessionAt(Long slotId, LocalDate date) {
        return jdbc.sql("SELECT id FROM public.sesiones_planificadas WHERE horario_id = :slot AND fecha = :date")
                .param("slot", slotId)
                .param("date", date)
                .query(Long.class)
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClassOutcome> findOutcome(Long slotId, LocalDate date) {
        return jdbc.sql("SELECT estado FROM public.ejecuciones_sesion WHERE horario_id = :slot AND fecha = :date")
                .param("slot", slotId)
                .param("date", date)
                .query(String.class)
                .optional()
                .map(ScheduleJdbcAdapter::outcomeOf);
    }

    static ClassOutcome outcomeOf(String estado) {
        if (estado == null) {
            return null;
        }
        return switch (estado) {
            case "REALIZADA" -> ClassOutcome.LOGRADA;
            case "REPROGRAMADA" -> ClassOutcome.APLAZADA;
            default -> null;
        };
    }
}
