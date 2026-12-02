package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.SessionDetail;
import org.springframework.jdbc.core.simple.JdbcClient;

final class SessionInstrumentRows {

    private SessionInstrumentRows() {
    }

    static SessionDetail.Instrument find(JdbcClient jdbc, Long sessionId, Long unitId) {
        record Row(Long instrumentId, String name, String type, Long criterionId, String criterion) {
        }
        var rows = jdbc.sql("""
                        SELECT i.id AS instrumento, i.nombre, i.tipo, ci.id AS criterio, ci.descripcion
                        FROM public.instrumentos_evaluacion i
                        JOIN public.criterios_instrumento ci ON ci.instrumento_id = i.id
                        JOIN public.criterios_evaluacion ce ON ce.id = ci.criterio_id
                        JOIN public.sesiones_competencias sc
                             ON sc.competencia_id = ce.competencia_id AND sc.sesion_id = :id
                        WHERE i.experiencia_id = :unit
                        ORDER BY i.id, ci.orden
                        """)
                .param("id", sessionId).param("unit", unitId)
                .query((rs, i) -> new Row(rs.getLong("instrumento"), rs.getString("nombre"), rs.getString("tipo"),
                        rs.getLong("criterio"), rs.getString("descripcion")))
                .list();
        if (rows.isEmpty()) {
            return null;
        }
        Long first = rows.get(0).instrumentId();
        var criteria = rows.stream()
                .filter(row -> row.instrumentId().equals(first))
                .map(row -> new SessionDetail.InstrumentCriterion(row.criterion(), jdbc.sql("""
                                SELECT codigo, descripcion FROM public.niveles_instrumento
                                WHERE criterio_instrumento_id = :c ORDER BY orden
                                """)
                        .param("c", row.criterionId())
                        .query((rs, i) -> new SessionDetail.Level(rs.getString("codigo"), rs.getString("descripcion")))
                        .list()))
                .toList();
        return new SessionDetail.Instrument(rows.get(0).name(), rows.get(0).type(), criteria);
    }
}
