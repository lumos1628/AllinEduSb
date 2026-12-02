package com.allinedu.scheduling.infrastructure.adapter.out.persistence;

import com.allinedu.scheduling.domain.model.ClassOutcome;
import com.allinedu.scheduling.domain.model.Slot;
import com.allinedu.scheduling.domain.port.out.ClassOutcomePort;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class OutcomeJdbcAdapter implements ClassOutcomePort {

    private final JdbcClient jdbc;

    OutcomeJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClassOutcome> find(Long slotId, LocalDate date) {
        return jdbc.sql("SELECT estado FROM public.ejecuciones_sesion WHERE horario_id = :slot AND fecha = :date")
                .param("slot", slotId)
                .param("date", date)
                .query(String.class)
                .optional()
                .map(ScheduleJdbcAdapter::outcomeOf);
    }

    @Override
    @Transactional
    public void markAchieved(Long sectionId, Slot slot, LocalDate date, Long sessionId, Long teacherId) {
        jdbc.sql("""
                        INSERT INTO public.ejecuciones_sesion
                            (sesion_planificada_id, seccion_id, cuenta_docente_id, fecha, hora_inicio, hora_fin,
                             estado, horario_id)
                        VALUES (:session, :section, :teacher, :date, :start, :end, 'REALIZADA', :slot)
                        ON CONFLICT (horario_id, fecha) WHERE horario_id IS NOT NULL
                        DO UPDATE SET estado = 'REALIZADA', motivo_cambio = NULL,
                                      sesion_planificada_id = EXCLUDED.sesion_planificada_id,
                                      cuenta_docente_id = EXCLUDED.cuenta_docente_id
                        """)
                .param("session", sessionId)
                .param("section", sectionId)
                .param("teacher", teacherId)
                .param("date", date)
                .param("start", slot.start())
                .param("end", slot.end())
                .param("slot", slot.id())
                .update();
    }

    @Override
    @Transactional
    public boolean clearAchieved(Long slotId, LocalDate date) {
        return jdbc.sql("""
                        DELETE FROM public.ejecuciones_sesion
                        WHERE horario_id = :slot AND fecha = :date AND estado = 'REALIZADA'
                        """)
                .param("slot", slotId)
                .param("date", date)
                .update() > 0;
    }
}
