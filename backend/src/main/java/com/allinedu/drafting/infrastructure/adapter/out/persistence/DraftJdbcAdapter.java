package com.allinedu.drafting.infrastructure.adapter.out.persistence;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.model.Knot;
import com.allinedu.drafting.domain.model.WovenDraft;
import com.allinedu.drafting.domain.port.out.DraftRepositoryPort;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * ADAPTADOR del puerto DraftRepositoryPort. Lee el contexto del generador cruzando
 * currículo y planificación (modelo de lectura propio del telar; por eso su SQL vive
 * aquí aunque toque tablas de planning), y guarda la generación y sus nudos.
 */
@Component
class DraftJdbcAdapter implements DraftRepositoryPort {

    private final JdbcClient jdbc;
    private final JsonMapper json = JsonMapper.builder().build();

    DraftJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<DraftContext> findDraftContext(Long sessionId, Long teacherId) {
        record Head(Long unitId, Long institutionId, String grade, String unitTitle, String situation,
                    String unitPurpose, int number, String title, String purpose, Integer minutes) {
        }
        // El grado sale de la sección del bloque si la sesión ya tiene fecha; si no, del destino de la unidad.
        Optional<Head> head = jdbc.sql("""
                        SELECT e.id AS unidad, pa.institucion_id, e.titulo AS unidad_titulo,
                               NULLIF(concat_ws(' ', e.situacion_significativa, e.pregunta_orientadora), '')
                                   AS situacion_significativa,
                               e.proposito AS unidad_proposito, s.numero_orden, s.titulo, s.proposito,
                               s.duracion_minutos,
                               COALESCE(
                                   (SELECT g.nombre FROM public.horarios_seccion h
                                    JOIN public.secciones sec ON sec.id = h.seccion_id
                                    JOIN public.grados_educativos g ON g.id = sec.grado_id
                                    WHERE h.id = s.horario_id),
                                   (SELECT g.nombre FROM public.destinos_planificacion dp
                                    JOIN public.secciones sec ON sec.id = dp.seccion_id
                                    JOIN public.grados_educativos g ON g.id = sec.grado_id
                                    WHERE dp.planificacion_anual_id = e.planificacion_anual_id
                                    ORDER BY sec.id LIMIT 1)) AS grado
                        FROM public.sesiones_planificadas s
                        JOIN public.experiencias_aprendizaje e ON e.id = s.experiencia_id
                        JOIN public.planificaciones_anuales pa ON pa.id = e.planificacion_anual_id
                        WHERE s.id = :id
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new Head(rs.getLong("unidad"), rs.getLong("institucion_id"), rs.getString("grado"),
                        rs.getString("unidad_titulo"), rs.getString("situacion_significativa"),
                        rs.getString("unidad_proposito"), rs.getInt("numero_orden"), rs.getString("titulo"),
                        rs.getString("proposito"), rs.getObject("duracion_minutos", Integer.class)))
                .optional();
        if (head.isEmpty()) {
            return Optional.empty();
        }
        Head h = head.get();

        record Comp(Long id, String name) {
        }
        List<Comp> comps = jdbc.sql("""
                        SELECT c.id, c.nombre FROM public.sesiones_competencias sc
                        JOIN public.competencias c ON c.id = sc.competencia_id
                        WHERE sc.sesion_id = :id ORDER BY c.nombre
                        """)
                .param("id", sessionId)
                .query((rs, i) -> new Comp(rs.getLong("id"), rs.getString("nombre")))
                .list();

        List<DraftContext.Competency> competencies = comps.stream().map(competency -> new DraftContext.Competency(
                competency.name(),
                jdbc.sql("SELECT nombre FROM public.capacidades WHERE competencia_id = :c ORDER BY orden")
                        .param("c", competency.id()).query(String.class).list(),
                jdbc.sql("""
                                SELECT dg.id, dg.descripcion, dg.fuente_pagina, dg.exige_material_concreto
                                FROM public.desempenos_grado dg
                                JOIN public.grados_educativos g ON g.id = dg.grado_id
                                WHERE dg.competencia_id = :c AND g.nombre = :grade
                                ORDER BY dg.id
                                """)
                        .param("c", competency.id()).param("grade", h.grade())
                        .query((rs, i) -> new DraftContext.Performance(rs.getLong("id"),
                                rs.getString("descripcion"), rs.getString("fuente_pagina"),
                                rs.getBoolean("exige_material_concreto")))
                        .list()))
                .toList();

        List<String> areas = jdbc.sql("""
                        SELECT DISTINCT a.nombre FROM public.sesiones_competencias sc
                        JOIN public.competencias_areas ca ON ca.competencia_id = sc.competencia_id
                        JOIN public.areas_curriculares a ON a.id = ca.area_curricular_id
                        WHERE sc.sesion_id = :id ORDER BY a.nombre
                        """)
                .param("id", sessionId).query(String.class).list();

        List<String> criteria = jdbc.sql("""
                        SELECT ce.descripcion FROM public.criterios_evaluacion ce
                        JOIN public.sesiones_competencias sc
                             ON sc.competencia_id = ce.competencia_id AND sc.sesion_id = :id
                        WHERE ce.experiencia_id = :unit ORDER BY ce.orden
                        """)
                .param("id", sessionId).param("unit", h.unitId()).query(String.class).list();

        // Los pasos de la institución para esas competencias; si la institución no tiene los
        // suyos, la plantilla base. Nunca las dos mezcladas. Dos competencias de la misma área
        // comparten secuencia: cada paso va una sola vez.
        Set<String> stepNames = new HashSet<>();
        List<DraftContext.Step> steps = jdbc.sql("""
                        SELECT pp.id, pp.nombre
                        FROM public.sesiones_competencias sc
                        JOIN LATERAL (
                            SELECT pd.id FROM public.procesos_didacticos pd
                            WHERE pd.competencia_id = sc.competencia_id AND pd.activo
                              AND (pd.institucion_id = :ie OR pd.institucion_id IS NULL)
                            ORDER BY pd.institucion_id NULLS LAST, pd.id
                            LIMIT 1) proceso ON true
                        JOIN public.pasos_proceso_didactico pp ON pp.proceso_id = proceso.id
                        WHERE sc.sesion_id = :id
                        ORDER BY sc.competencia_id, pp.orden
                        """)
                .param("id", sessionId).param("ie", h.institutionId())
                .query((rs, i) -> new DraftContext.Step(rs.getLong("id"), rs.getString("nombre")))
                .list().stream()
                .filter(step -> stepNames.add(step.name()))
                .toList();

        // Las sesiones anteriores, para que el borrador siga el hilo de la unidad.
        List<String> previous = new ArrayList<>(jdbc.sql("""
                        SELECT numero_orden, titulo, proposito FROM public.sesiones_planificadas
                        WHERE experiencia_id = :unit AND numero_orden < :n AND estado <> 'ARCHIVADA'
                        ORDER BY numero_orden DESC
                        LIMIT 3
                        """)
                .param("unit", h.unitId()).param("n", h.number())
                .query((rs, i) -> "Sesión " + rs.getInt("numero_orden") + ": " + rs.getString("titulo")
                        + (rs.getString("proposito") != null ? " (" + rs.getString("proposito") + ")" : ""))
                .list());
        Collections.reverse(previous);

        return Optional.of(new DraftContext(h.grade(), areas, h.unitTitle(), h.situation(), h.unitPurpose(),
                h.title(), h.purpose(), h.minutes() == null ? 90 : h.minutes(), competencies, criteria, steps,
                List.copyOf(previous), findClassroom(teacherId), List.of(), List.of(), List.of()));
    }

    @Override
    public List<Long> findSessionsWithoutSequence(Long unitId) {
        return jdbc.sql("""
                        SELECT s.id FROM public.sesiones_planificadas s
                        WHERE s.experiencia_id = :unit AND s.estado = 'BORRADOR'
                          AND NOT EXISTS (SELECT 1 FROM public.actividades_sesion a WHERE a.sesion_id = s.id)
                        ORDER BY s.numero_orden
                        """)
                .param("unit", unitId).query(Long.class).list();
    }

    @Override
    public boolean answerKnot(Long sessionId, Long knotId, String state, String answer, Long teacherId) {
        return jdbc.sql("""
                        UPDATE public.nudos_sesion
                        SET estado = :state, respuesta = :answer, resuelto_por = :teacher, resuelto_at = now()
                        WHERE id = :knot AND sesion_id = :id
                          AND generacion_id = (SELECT max(g.id) FROM public.generaciones_sesion g
                                               WHERE g.sesion_id = :id)
                        """)
                .param("state", state).param("answer", answer).param("teacher", teacherId)
                .param("knot", knotId).param("id", sessionId)
                .update() > 0;
    }

    @Override
    public String findClassroom(Long teacherId) {
        return jdbc.sql("SELECT texto FROM public.contextos_aula WHERE cuenta_usuario_id = :t")
                .param("t", teacherId).query(String.class).optional().orElse("");
    }

    @Override
    public void saveClassroom(Long teacherId, String text) {
        jdbc.sql("""
                        INSERT INTO public.contextos_aula (cuenta_usuario_id, texto, updated_at)
                        VALUES (:t, :text, now())
                        ON CONFLICT (cuenta_usuario_id) DO UPDATE SET texto = excluded.texto, updated_at = now()
                        """)
                .param("t", teacherId).param("text", text).update();
    }

    @Override
    public void saveGenerationAndKnots(Long sessionId, Long teacherId, WovenDraft woven) {
        GeneratedDraft draft = woven.draft();
        Long generationId = jdbc.sql("""
                        INSERT INTO public.generaciones_sesion
                            (sesion_id, solicitada_por, modelo, version_prompt, indicaciones, salida, intentos,
                             duracion_ms)
                        VALUES (:id, :teacher, :model, :version, :indications, CAST(:output AS jsonb), :attempts, :ms)
                        RETURNING id
                        """)
                .param("id", sessionId).param("teacher", teacherId)
                .param("model", cut(Objects.requireNonNullElse(draft.model(), "desconocido"), 80))
                .param("version", cut(Objects.requireNonNullElse(draft.promptVersion(), "desconocida"), 20))
                .param("indications", woven.indicationsText())
                .param("output", json.writeValueAsString(draft))
                .param("attempts", woven.attempts())
                .param("ms", (int) Math.min(woven.durationMs(), Integer.MAX_VALUE))
                .query(Long.class).single();

        for (Knot knot : woven.knots()) {
            jdbc.sql("""
                            INSERT INTO public.nudos_sesion (sesion_id, generacion_id, tipo, pregunta, fragmento)
                            VALUES (:id, :generation, :type, :question, :fragment)
                            """)
                    .param("id", sessionId).param("generation", generationId).param("type", knot.type())
                    .param("question", knot.question()).param("fragment", knot.fragment())
                    .update();
        }
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
