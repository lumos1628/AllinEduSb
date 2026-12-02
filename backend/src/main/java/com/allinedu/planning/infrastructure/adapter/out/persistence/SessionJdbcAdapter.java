package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.model.SessionEdit;
import com.allinedu.planning.domain.port.out.SessionRepositoryPort;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class SessionJdbcAdapter implements SessionRepositoryPort {

    private final JdbcClient jdbc;

    SessionJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SessionDetail> findSession(Long sessionId) {
        record Head(Long id, Long unitId, String unitTitle, int number, String title, String purpose,
                    Integer minutes, String status, boolean generated, Instant editedAt, Instant approvedAt) {
        }
        Optional<Head> head = jdbc.sql("""
                        SELECT s.id, s.experiencia_id, e.titulo AS unidad, s.numero_orden, s.titulo,
                               s.proposito, s.duracion_minutos, s.estado, s.origen, s.editada_at, s.aprobada_at
                        FROM public.sesiones_planificadas s
                        LEFT JOIN public.experiencias_aprendizaje e ON e.id = s.experiencia_id
                        WHERE s.id = :id
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new Head(rs.getLong("id"), (Long) rs.getObject("experiencia_id"),
                        rs.getString("unidad"), rs.getInt("numero_orden"), rs.getString("titulo"),
                        rs.getString("proposito"), (Integer) rs.getObject("duracion_minutos", Integer.class),
                        rs.getString("estado"), "GENERADA".equals(rs.getString("origen")),
                        instant(rs.getObject("editada_at", OffsetDateTime.class)),
                        instant(rs.getObject("aprobada_at", OffsetDateTime.class))))
                .optional();
        if (head.isEmpty()) {
            return Optional.empty();
        }
        Head h = head.get();

        var competencies = jdbc.sql("""
                        SELECT c.nombre FROM public.sesiones_competencias sc
                        JOIN public.competencias c ON c.id = sc.competencia_id
                        WHERE sc.sesion_id = :id ORDER BY c.nombre
                        """)
                .param("id", sessionId).query(String.class).list();

        var criteria = jdbc.sql("""
                        SELECT ce.descripcion FROM public.criterios_evaluacion ce
                        JOIN public.sesiones_competencias sc
                             ON sc.competencia_id = ce.competencia_id AND sc.sesion_id = :id
                        WHERE ce.experiencia_id = :unit
                        ORDER BY ce.orden
                        """)
                .param("id", sessionId).param("unit", h.unitId()).query(String.class).list();

        var evidences = jdbc.sql("""
                        SELECT descripcion, formato FROM public.evidencias_previstas
                        WHERE sesion_id = :id ORDER BY id
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new SessionDetail.Evidence(rs.getString("descripcion"), rs.getString("formato")))
                .list();

        var dua = jdbc.sql("""
                        SELECT p.nombre, sd.descripcion, sd.origen FROM public.sesiones_dua sd
                        JOIN public.pautas_dua p ON p.id = sd.pauta_dua_id
                        WHERE sd.sesion_id = :id ORDER BY p.orden
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new SessionDetail.Note(rs.getString("nombre"), rs.getString("descripcion"),
                        "GENERADA".equals(rs.getString("origen"))))
                .list();

        var approaches = jdbc.sql("""
                        SELECT e.nombre, se.accion_observable FROM public.sesiones_enfoques se
                        JOIN public.enfoques_transversales e ON e.id = se.enfoque_id
                        WHERE se.sesion_id = :id ORDER BY e.nombre
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new SessionDetail.Note(rs.getString("nombre"),
                        rs.getString("accion_observable"), false))
                .list();

        var materials = jdbc.sql("""
                        SELECT COALESCE(m.nombre, sm.descripcion) AS nombre, sm.cantidad, sm.caracter,
                               CASE WHEN m.id IS NULL THEN NULL ELSE sm.descripcion END AS descripcion, sm.origen
                        FROM public.sesiones_materiales sm
                        LEFT JOIN public.materiales_educativos m ON m.id = sm.material_id
                        WHERE sm.sesion_id = :id ORDER BY sm.id
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new SessionDetail.Material(rs.getString("nombre"),
                        (Integer) rs.getObject("cantidad", Integer.class), rs.getString("caracter"),
                        rs.getString("descripcion"), "GENERADA".equals(rs.getString("origen"))))
                .list();

        var activities = jdbc.sql("""
                        SELECT id, numero_orden, momento, titulo, instrucciones, duracion_minutos, origen
                        FROM public.actividades_sesion WHERE sesion_id = :id ORDER BY numero_orden
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new SessionDetail.Activity(rs.getLong("id"), rs.getInt("numero_orden"),
                        rs.getString("momento"), rs.getString("titulo"), rs.getString("instrucciones"),
                        rs.getObject("duracion_minutos", Integer.class), "GENERADA".equals(rs.getString("origen"))))
                .list();

        return Optional.of(new SessionDetail(h.id(), h.unitId(), h.unitTitle(), h.number(), h.title(),
                h.purpose(), h.minutes(), h.status(), h.generated(), h.editedAt(), h.approvedAt(), competencies,
                criteria, evidences, SessionInstrumentRows.find(jdbc, sessionId, h.unitId()), dua, approaches,
                materials, activities, KnotRows.latest(jdbc, sessionId)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findSessionUnitId(Long sessionId) {
        return jdbc.sql("""
                        SELECT experiencia_id FROM public.sesiones_planificadas
                        WHERE id = :id AND experiencia_id IS NOT NULL
                        """)
                .param("id", sessionId)
                .query(Long.class)
                .optional();
    }

    @Override
    @Transactional
    public void approveSession(Long sessionId, Long teacherId, Instant approvedAt) {
        jdbc.sql("""
                        UPDATE public.sesiones_planificadas
                        SET estado = 'PUBLICADA', aprobada_por = :teacher, aprobada_at = :at
                        WHERE id = :id AND estado = 'BORRADOR'
                        """)
                .param("id", sessionId)
                .param("teacher", teacherId)
                .param("at", OffsetDateTime.ofInstant(approvedAt, ZoneOffset.UTC))
                .update();
    }

    @Override
    @Transactional
    public void updateSession(Long sessionId, Long unitId, SessionEdit edit, Long teacherId, Instant editedAt) {
        OffsetDateTime at = OffsetDateTime.ofInstant(editedAt, ZoneOffset.UTC);
        jdbc.sql("""
                        UPDATE public.sesiones_planificadas
                        SET titulo = :title, proposito = :purpose, duracion_minutos = :minutes,
                            editada_por = :teacher, editada_at = :at
                        WHERE id = :id
                        """)
                .param("id", sessionId)
                .param("title", edit.title())
                .param("purpose", edit.purpose())
                .param("minutes", edit.durationMinutes())
                .param("teacher", teacherId)
                .param("at", at)
                .update();

        saveEvidence(sessionId, unitId, edit.evidence());
        saveActivities(sessionId, edit.activities(), at);
    }

    private void saveEvidence(Long sessionId, Long unitId, String evidence) {
        Optional<Long> first = jdbc.sql("""
                        SELECT id FROM public.evidencias_previstas WHERE sesion_id = :id ORDER BY id LIMIT 1
                        """)
                .param("id", sessionId).query(Long.class).optional();
        if (evidence == null) {
            jdbc.sql("DELETE FROM public.evidencias_previstas WHERE sesion_id = :id")
                    .param("id", sessionId).update();
        } else if (first.isPresent()) {
            jdbc.sql("UPDATE public.evidencias_previstas SET descripcion = :d WHERE id = :e")
                    .param("d", evidence).param("e", first.get()).update();
        } else if (unitId != null) {
            jdbc.sql("""
                            INSERT INTO public.evidencias_previstas (experiencia_id, sesion_id, descripcion)
                            VALUES (:unit, :id, :d)
                            """)
                    .param("unit", unitId).param("id", sessionId).param("d", evidence).update();
        }
    }

    private void saveActivities(Long sessionId, List<SessionEdit.ActivityEdit> activities, OffsetDateTime at) {
        record Existing(Long id, String moment, String title, String instructions, Integer minutes) {
        }
        Map<Long, Existing> existing = jdbc.sql("""
                        SELECT id, momento, titulo, instrucciones, duracion_minutos
                        FROM public.actividades_sesion WHERE sesion_id = :id
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new Existing(rs.getLong("id"), rs.getString("momento"), rs.getString("titulo"),
                        rs.getString("instrucciones"), rs.getObject("duracion_minutos", Integer.class)))
                .list().stream()
                .collect(Collectors.toMap(Existing::id, Function.identity()));

        List<Long> kept = activities.stream().map(SessionEdit.ActivityEdit::id).filter(existing::containsKey).toList();
        existing.keySet().stream().filter(id -> !kept.contains(id)).forEach(id ->
                jdbc.sql("DELETE FROM public.actividades_sesion WHERE id = :id").param("id", id).update());
        jdbc.sql("UPDATE public.actividades_sesion SET numero_orden = numero_orden + 1000 WHERE sesion_id = :id")
                .param("id", sessionId).update();

        int order = 1;
        for (SessionEdit.ActivityEdit activity : activities) {
            Existing old = activity.id() == null ? null : existing.get(activity.id());
            if (old == null) {
                jdbc.sql("""
                                INSERT INTO public.actividades_sesion
                                    (sesion_id, numero_orden, momento, titulo, instrucciones, duracion_minutos,
                                     origen, editada_at)
                                VALUES (:session, :order, :moment, :title, :instructions, :minutes, 'DOCENTE', :at)
                                """)
                        .param("session", sessionId).param("order", order).param("moment", activity.moment())
                        .param("title", activity.title()).param("instructions", activity.instructions())
                        .param("minutes", activity.minutes()).param("at", at)
                        .update();
            } else {
                boolean changed = !Objects.equals(old.moment(), activity.moment())
                        || !Objects.equals(old.title(), activity.title())
                        || !Objects.equals(old.instructions(), activity.instructions())
                        || !Objects.equals(old.minutes(), activity.minutes());
                jdbc.sql(changed ? """
                                UPDATE public.actividades_sesion
                                SET numero_orden = :order, momento = :moment, titulo = :title,
                                    instrucciones = :instructions, duracion_minutos = :minutes,
                                    origen = 'DOCENTE', editada_at = :at
                                WHERE id = :id
                                """ : """
                                UPDATE public.actividades_sesion SET numero_orden = :order WHERE id = :id
                                """)
                        .param("id", activity.id()).param("order", order)
                        .param("moment", activity.moment()).param("title", activity.title())
                        .param("instructions", activity.instructions()).param("minutes", activity.minutes())
                        .param("at", at)
                        .update();
            }
            order++;
        }
    }

    private static Instant instant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
