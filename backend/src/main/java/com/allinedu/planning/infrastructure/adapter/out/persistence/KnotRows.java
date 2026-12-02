package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.Knot;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Lectura de los nudos vigentes de una sesión: los del último borrador generado.
 * Los nudos los escribe drafting; planning solo los lee para mostrar la sesión.
 * Se queda aquí a propósito: moverlo a drafting crearía un ciclo planning → drafting.
 */
final class KnotRows {

    private KnotRows() {
    }

    static List<Knot> latest(JdbcClient jdbc, Long sessionId) {
        return jdbc.sql("""
                        SELECT n.id, n.tipo, n.pregunta, n.fragmento, n.estado, n.respuesta
                        FROM public.nudos_sesion n
                        WHERE n.sesion_id = :id
                          AND n.generacion_id = (SELECT max(g.id) FROM public.generaciones_sesion g
                                                 WHERE g.sesion_id = :id)
                        ORDER BY n.id
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new Knot(rs.getLong("id"), rs.getString("tipo"), rs.getString("pregunta"),
                        rs.getString("fragmento"), rs.getString("estado"), rs.getString("respuesta")))
                .list();
    }
}
