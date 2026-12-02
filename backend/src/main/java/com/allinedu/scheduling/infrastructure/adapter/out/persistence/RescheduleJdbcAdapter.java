package com.allinedu.scheduling.infrastructure.adapter.out.persistence;

import com.allinedu.scheduling.domain.model.ClassOccurrence;
import com.allinedu.scheduling.domain.model.MotivoReacomodo;
import com.allinedu.scheduling.domain.model.Reschedule;
import com.allinedu.scheduling.domain.model.RescheduleDecision;
import com.allinedu.scheduling.domain.port.out.RescheduleRepositoryPort;
import com.allinedu.scheduling.domain.port.out.ScheduleReadPort;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class RescheduleJdbcAdapter implements RescheduleRepositoryPort {

    private final JdbcClient jdbc;
    private final ScheduleReadPort schedule;

    RescheduleJdbcAdapter(JdbcClient jdbc, ScheduleReadPort schedule) {
        this.jdbc = jdbc;
        this.schedule = schedule;
    }

    @Override
    public List<ClassOccurrence> findTeacherClasses(Long sectionId, Long teacherId, LocalDate from, LocalDate to) {
        return schedule.findTeacherClasses(sectionId, teacherId, from, to);
    }

    @Override
    @Transactional
    public void save(RescheduleDecision decision) {
        Long id = jdbc.sql("""
                        INSERT INTO public.reacomodos
                            (seccion_id, experiencia_id, horario_id, fecha, motivo, todo_el_dia, actividad,
                             decision, sin_cambios, mostrado_at, decidido_por)
                        VALUES (:section, :unit, :slot, :date, :reason, :wholeDay, :activity,
                                :decision, :unchanged, :shownAt, :teacher)
                        RETURNING id
                        """)
                .param("section", decision.sectionId())
                .param("unit", decision.unitId())
                .param("slot", decision.slotId())
                .param("date", decision.date())
                .param("reason", decision.reason().name())
                .param("wholeDay", decision.wholeDay())
                .param("activity", decision.activity())
                .param("decision", decision.applied() ? "APLICADO" : "DESCARTADO")
                .param("unchanged", decision.unchanged())
                .param("shownAt", decision.shownAt() == null ? null
                        : OffsetDateTime.ofInstant(decision.shownAt(), ZoneOffset.UTC))
                .param("teacher", decision.teacherId())
                .query(Long.class)
                .single();
        if (!decision.applied()) {
            return;
        }

        for (Reschedule.Move move : decision.moves()) {
            jdbc.sql("""
                            INSERT INTO public.reacomodos_movimientos
                                (reacomodo_id, sesion_id, horario_antes, fecha_antes, horario_despues, fecha_despues)
                            VALUES (:reschedule, :session, :fromSlot, :fromDate, :toSlot, :toDate)
                            """)
                    .param("reschedule", id)
                    .param("session", move.from().session().id())
                    .param("fromSlot", move.from().slotId())
                    .param("fromDate", move.from().date())
                    .param("toSlot", move.to() == null ? null : move.to().slotId())
                    .param("toDate", move.to() == null ? null : move.to().date())
                    .update();
        }

        String reason = decision.reason() == MotivoReacomodo.NO_SE_LOGRO ? "No se logró"
                : (decision.activity() == null || decision.activity().isBlank()
                        ? "Una actividad ocupó la hora" : decision.activity());
        for (Reschedule.Move move : decision.postponed()) {
            jdbc.sql("""
                            INSERT INTO public.ejecuciones_sesion
                                (sesion_planificada_id, seccion_id, cuenta_docente_id, fecha, hora_inicio, hora_fin,
                                 estado, motivo_cambio, horario_id)
                            SELECT :session, :section, :teacher, :date, h.hora_inicio, h.hora_fin,
                                   'REPROGRAMADA', :reason, h.id
                            FROM public.horarios_seccion h WHERE h.id = :slot
                            ON CONFLICT (horario_id, fecha) WHERE horario_id IS NOT NULL
                            DO UPDATE SET estado = 'REPROGRAMADA', motivo_cambio = EXCLUDED.motivo_cambio,
                                          sesion_planificada_id = EXCLUDED.sesion_planificada_id,
                                          cuenta_docente_id = EXCLUDED.cuenta_docente_id
                            """)
                    .param("session", move.from().session().id())
                    .param("section", decision.sectionId())
                    .param("teacher", decision.teacherId())
                    .param("date", move.from().date())
                    .param("reason", reason)
                    .param("slot", move.from().slotId())
                    .update();
        }
    }
}
