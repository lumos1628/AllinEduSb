package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.GeneratedContent;
import com.allinedu.planning.domain.port.out.GeneratedContentRepositoryPort;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Las tablas de contenido de la sesión son de planning. Este adaptador aplica la
 * parte de saveGeneratedDraft que las toca; el registro de la generación y los
 * nudos los escribe drafting en la misma transacción.
 */
@Component
class GeneratedContentJdbcAdapter implements GeneratedContentRepositoryPort {

    private static final Set<String> DUA_PRINCIPLES = Set.of(
            "REPRESENTACION", "ACCION_EXPRESION", "COMPROMISO");

    private final JdbcClient jdbc;

    GeneratedContentJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void replaceWithGenerated(Long sessionId, Long unitId, GeneratedContent content) {
        jdbc.sql("DELETE FROM public.actividades_sesion WHERE sesion_id = :id").param("id", sessionId).update();
        for (int i = 0; i < content.activities().size(); i++) {
            GeneratedContent.Activity activity = content.activities().get(i);
            jdbc.sql("""
                            INSERT INTO public.actividades_sesion
                                (sesion_id, numero_orden, momento, titulo, instrucciones, duracion_minutos,
                                 paso_proceso_id, origen)
                            VALUES (:session, :order, :moment, :title, :instructions, :minutes, :step, 'GENERADA')
                            """)
                    .param("session", sessionId).param("order", i + 1).param("moment", activity.moment())
                    .param("title", cut(activity.title(), 180)).param("instructions", activity.instructions())
                    .param("minutes", activity.minutes()).param("step", activity.stepId())
                    .update();
        }

        boolean hasEvidence = jdbc.sql("SELECT EXISTS (SELECT 1 FROM public.evidencias_previstas WHERE sesion_id = :id)")
                .param("id", sessionId).query(Boolean.class).single();
        if (!hasEvidence && content.evidence() != null && !content.evidence().isBlank()) {
            jdbc.sql("""
                            INSERT INTO public.evidencias_previstas (experiencia_id, sesion_id, descripcion)
                            VALUES (:unit, :id, :d)
                            """)
                    .param("unit", unitId).param("id", sessionId).param("d", content.evidence().trim()).update();
        }

        // DUA: lo que escribió el docente se respeta; solo se completan los principios que faltan.
        jdbc.sql("DELETE FROM public.sesiones_dua WHERE sesion_id = :id AND origen = 'GENERADA'")
                .param("id", sessionId).update();
        for (GeneratedContent.Dua dua : content.dua()) {
            if (dua.text() == null || dua.text().isBlank() || !DUA_PRINCIPLES.contains(dua.principle())) {
                continue;
            }
            jdbc.sql("""
                            INSERT INTO public.sesiones_dua (sesion_id, pauta_dua_id, descripcion, origen)
                            SELECT :id, p.id, :text, 'GENERADA' FROM public.pautas_dua p WHERE p.codigo = :code
                            ON CONFLICT (sesion_id, pauta_dua_id) DO NOTHING
                            """)
                    .param("id", sessionId).param("text", dua.text().trim()).param("code", dua.principle())
                    .update();
        }

        // Materiales: si el docente ya eligió los suyos, el borrador no agrega otros.
        jdbc.sql("DELETE FROM public.sesiones_materiales WHERE sesion_id = :id AND origen = 'GENERADA'")
                .param("id", sessionId).update();
        boolean teacherMaterials = jdbc.sql("SELECT EXISTS (SELECT 1 FROM public.sesiones_materiales WHERE sesion_id = :id)")
                .param("id", sessionId).query(Boolean.class).single();
        if (!teacherMaterials) {
            for (GeneratedContent.Material material : content.materials()) {
                if (material.name() == null || material.name().isBlank()) {
                    continue;
                }
                // OBLIGATORIO solo con un desempeño que lo exija: la base lo verifica (check de la tabla).
                boolean required = material.required() && content.concreteMaterialSourceId() != null;
                jdbc.sql("""
                                INSERT INTO public.sesiones_materiales
                                    (sesion_id, descripcion, cantidad, caracter, desempeno_id, origen)
                                VALUES (:id, :name, :quantity, :character, :performance, 'GENERADA')
                                """)
                        .param("id", sessionId).param("name", cut(material.name().trim(), 240))
                        .param("quantity", material.quantity() != null && material.quantity() > 0
                                && material.quantity() < 1000 ? material.quantity() : null)
                        .param("character", required ? "OBLIGATORIO" : "SUGERIDO")
                        .param("performance", required ? content.concreteMaterialSourceId() : null)
                        .update();
            }
        }

        jdbc.sql("""
                        UPDATE public.sesiones_planificadas
                        SET origen = 'GENERADA', estado = 'BORRADOR',
                            aprobada_por = NULL, aprobada_at = NULL, editada_por = NULL, editada_at = NULL
                        WHERE id = :id
                        """)
                .param("id", sessionId).update();
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
