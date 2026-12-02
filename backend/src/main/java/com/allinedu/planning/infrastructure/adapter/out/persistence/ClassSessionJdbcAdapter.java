package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.SessionMove;
import com.allinedu.planning.domain.port.out.ClassSessionRepositoryPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class ClassSessionJdbcAdapter implements ClassSessionRepositoryPort {

    private final JdbcClient jdbc;

    ClassSessionJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public Long createForClass(Long unitId, Long areaId, Long slotId, int minutes, LocalDate date, String title,
                               Long teacherId, Instant editedAt) {
        OffsetDateTime at = OffsetDateTime.ofInstant(editedAt, ZoneOffset.UTC);
        Long id = jdbc.sql("""
                        INSERT INTO public.sesiones_planificadas
                            (experiencia_id, numero_orden, titulo, duracion_minutos, estado, origen,
                             horario_id, fecha, editada_por, editada_at)
                        VALUES (:unit,
                                (SELECT coalesce(max(numero_orden), 0) + 1 FROM public.sesiones_planificadas
                                 WHERE experiencia_id = :unit),
                                :title, :minutes, 'BORRADOR', 'DOCENTE', :slot, :date, :teacher, :at)
                        RETURNING id
                        """)
                .param("unit", unitId)
                .param("title", title)
                .param("minutes", minutes)
                .param("slot", slotId)
                .param("date", date)
                .param("teacher", teacherId)
                .param("at", at)
                .query(Long.class)
                .single();
        jdbc.sql("""
                        INSERT INTO public.sesiones_competencias (sesion_id, competencia_id)
                        SELECT :id, ec.competencia_id
                        FROM public.experiencias_competencias ec
                        JOIN public.competencias_areas ca ON ca.competencia_id = ec.competencia_id
                        WHERE ec.experiencia_id = :unit AND ca.area_curricular_id = :area
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", id)
                .param("unit", unitId)
                .param("area", areaId)
                .update();
        return id;
    }

    @Override
    @Transactional
    public void assignToClass(Long unitId, Long areaId, Long sessionId, Long slotId, LocalDate date) {
        Boolean candidate = jdbc.sql("""
                        SELECT EXISTS (
                            SELECT 1 FROM public.sesiones_planificadas s
                            WHERE s.id = :session
                              AND s.experiencia_id = :unit
                              AND s.fecha IS NULL
                              AND EXISTS (
                                  SELECT 1 FROM public.sesiones_competencias sc
                                  JOIN public.competencias_areas ca ON ca.competencia_id = sc.competencia_id
                                  WHERE sc.sesion_id = s.id AND ca.area_curricular_id = :area))
                        """)
                .param("session", sessionId)
                .param("unit", unitId)
                .param("area", areaId)
                .query(Boolean.class)
                .single();
        if (!Boolean.TRUE.equals(candidate)) {
            throw new BusinessRuleException("Esa sesión ya tiene fecha o no es de esta área y unidad.");
        }
        jdbc.sql("""
                        UPDATE public.sesiones_planificadas
                        SET horario_id = :slot, fecha = :date
                        WHERE id = :id
                        """)
                .param("id", sessionId)
                .param("slot", slotId)
                .param("date", date)
                .update();
    }

    @Override
    @Transactional
    public void moveSessions(List<SessionMove> moves) {
        for (SessionMove move : moves) {
            jdbc.sql("UPDATE public.sesiones_planificadas SET horario_id = NULL, fecha = NULL WHERE id = :id")
                    .param("id", move.sessionId())
                    .update();
        }
        for (SessionMove move : moves) {
            if (move.toSlotId() != null) {
                jdbc.sql("UPDATE public.sesiones_planificadas SET horario_id = :slot, fecha = :date WHERE id = :id")
                        .param("id", move.sessionId())
                        .param("slot", move.toSlotId())
                        .param("date", move.toDate())
                        .update();
            }
        }
    }
}
