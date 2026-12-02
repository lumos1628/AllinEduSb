package com.allinedu.drafting.infrastructure.adapter.out.llm;

import com.allinedu.drafting.domain.model.DraftContext;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * El prompt pedagógico del telar: instrucciones, esquema de salida y cómo se arma
 * el pedido. Vive en el core (no en el gateway): el gateway no sabe de sesiones.
 */
public final class TelarPrompt {

    /** Cambia cuando cambian las instrucciones o el esquema: se guarda con cada borrador para medir. */
    public static final String PROMPT_VERSION = "telar-6";

    public static final String SYSTEM = """
            Eres un asistente que propone BORRADORES de sesiones de aprendizaje para docentes de \
            primaria de escuelas públicas del Perú, según el Currículo Nacional de la Educación Básica (CNEB). \
            La docente revisa y aprueba todo lo que propones.
            Reglas:
            - Escribe en español claro, en tercera persona y sin adornos ("Los estudiantes...", "La docente...").
            - Organiza la sesión en tres momentos: INICIO, DESARROLLO y CIERRE.
            - El DESARROLLO es la parte central y la más larga. Si la institución tiene pasos didácticos, el \
            DESARROLLO tiene una actividad por paso, en ese orden, aunque sean seis, y en "paso" va el número \
            del paso que trabaja (0 en INICIO y CIERRE).
            - El INICIO es breve, una o dos actividades, y va en este orden: recordar una o dos normas de \
            convivencia; despertar el interés con una situación o una pregunta ligada a la situación \
            significativa; recoger los saberes previos con preguntas concretas; comunicar el propósito con \
            palabras para los estudiantes ("Hoy aprenderemos a...") y los criterios de evaluación.
            - En cada actividad del DESARROLLO di cómo se organizan los estudiantes (en grupos, en parejas o \
            de forma individual) y qué hace la docente mientras trabajan: acompaña, pregunta y retroalimenta.
            - Cuando los estudiantes practiquen por su cuenta, que lo hagan en una ficha de aplicación. No \
            escribas el contenido de la ficha: se prepara aparte.
            - El CIERRE es breve y tiene preguntas de metacognición (¿qué aprendimos?, ¿cómo lo aprendimos?, ¿para qué \
            nos sirve?) y una autoevaluación breve de los estudiantes con los criterios (lo logré, estoy \
            intentando, necesito apoyo). Si el tema lo permite, termina con una tarea corta para casa que no \
            exija comprar nada ni la ayuda de un adulto.
            - Si algún desempeño exige material concreto, úsalo en el desarrollo y anótalo como obligatorio.
            - Los minutos de todas las actividades deben sumar exactamente la duración de la sesión.
            - Continúa el hilo de la unidad: retoma lo de las sesiones anteriores cuando ayude.
            - Si la docente contó cómo es su aula y su comunidad, úsalo y no lo supongas. Prefiere los \
            materiales que dijo tener; si no dijo nada, materiales baratos y comunes en una escuela pública.
            - Si tuviste que imaginar algo del lugar, de la comunidad o de los recursos del aula que no está \
            en la información (un mercado, un río, una fiesta, un material que no es común), decláralo en \
            "supuestos". Solo lo que cambiaría la actividad si no fuera cierto. No declares lo que la docente \
            ya contó de su aula, ni materiales que hay en cualquier aula (papel, plumones, colores, tijeras), \
            ni lo que saben los estudiantes. Escribe cada supuesto como un hecho corto ("hay un mercado cerca \
            de la escuela"), sin "se asume" ni "supuse". En "frase" copia un fragmento exacto y corto (de 3 a \
            10 palabras) de la actividad donde lo usas. Como máximo tres; lo normal es ninguno o uno.
            - No escribas etiquetas como "(obligatorio)" o "(material concreto)" dentro de las instrucciones.
            - El DUA son tres frases concretas para esta sesión: cómo se representa el contenido, cómo pueden \
            expresar lo aprendido y cómo se los motiva.
            - Usa solo la información dada. No inventes nombres de estudiantes, datos personales, \
            diagnósticos ni calificaciones: la evaluación y las decisiones las toma la docente.
            - La evidencia de aprendizaje es lo que producen o hacen los estudiantes y permite ver los criterios. \
            Termina la evidencia diciendo con qué instrumento la registra la docente: escala de valoración o \
            lista de cotejo.
            - Si la docente dio indicaciones para este borrador, cúmplelas aunque cambien lo anterior.
            """;

    public static final Map<String, Object> SCHEMA = Map.of(
            "type", "OBJECT",
            "properties", Map.of(
                    "evidencia", Map.of("type", "STRING"),
                    "actividades", Map.of(
                            "type", "ARRAY",
                            "items", Map.of(
                                    "type", "OBJECT",
                                    "properties", Map.of(
                                            "momento", Map.of("type", "STRING",
                                                    "enum", List.of("INICIO", "DESARROLLO", "CIERRE")),
                                            "titulo", Map.of("type", "STRING"),
                                            "instrucciones", Map.of("type", "STRING"),
                                            "minutos", Map.of("type", "INTEGER"),
                                            "paso", Map.of("type", "INTEGER")),
                                    "required", List.of("momento", "titulo", "instrucciones", "minutos", "paso"))),
                    "dua", Map.of(
                            "type", "OBJECT",
                            "properties", Map.of(
                                    "representacion", Map.of("type", "STRING"),
                                    "accion_expresion", Map.of("type", "STRING"),
                                    "compromiso", Map.of("type", "STRING")),
                            "required", List.of("representacion", "accion_expresion", "compromiso")),
                    "materiales", Map.of(
                            "type", "ARRAY",
                            "items", Map.of(
                                    "type", "OBJECT",
                                    "properties", Map.of(
                                            "nombre", Map.of("type", "STRING"),
                                            "cantidad", Map.of("type", "INTEGER"),
                                            "obligatorio", Map.of("type", "BOOLEAN")),
                                    "required", List.of("nombre", "obligatorio"))),
                    "supuestos", Map.of(
                            "type", "ARRAY",
                            "items", Map.of(
                                    "type", "OBJECT",
                                    "properties", Map.of(
                                            "supuesto", Map.of("type", "STRING"),
                                            "frase", Map.of("type", "STRING")),
                                    "required", List.of("supuesto", "frase")))),
            "required", List.of("evidencia", "actividades", "dua", "materiales", "supuestos"));

    private TelarPrompt() {
    }

    public static String prompt(DraftContext context) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Propón la sesión completa: secuencia didáctica, evidencia, DUA, materiales y supuestos.\n\n");
        prompt.append("Grado: ").append(context.grade()).append('\n');
        if (!context.areas().isEmpty()) {
            prompt.append("Área: ").append(String.join(", ", context.areas())).append('\n');
        }
        prompt.append("Unidad: ").append(context.unitTitle()).append('\n');
        if (context.unitSituation() != null) {
            prompt.append("Situación significativa: ").append(context.unitSituation()).append('\n');
        }
        if (context.unitPurpose() != null) {
            prompt.append("Propósito de la unidad: ").append(context.unitPurpose()).append('\n');
        }
        if (!context.previousSessions().isEmpty()) {
            prompt.append("Sesiones anteriores de la unidad:\n");
            context.previousSessions().forEach(session -> prompt.append("- ").append(session).append('\n'));
        }
        prompt.append("\nSesión: ").append(context.sessionTitle()).append('\n');
        if (context.sessionPurpose() != null) {
            prompt.append("Propósito de la sesión: ").append(context.sessionPurpose()).append('\n');
        }
        prompt.append("Duración: ").append(context.durationMinutes()).append(" minutos\n");
        for (DraftContext.Competency competency : context.competencies()) {
            prompt.append("\nCompetencia: ").append(competency.name()).append('\n');
            if (!competency.capacities().isEmpty()) {
                prompt.append("Capacidades: ").append(String.join("; ", competency.capacities())).append('\n');
            }
            if (!competency.performances().isEmpty()) {
                prompt.append("Desempeños del grado (Programa Curricular de Primaria):\n");
                prompt.append(competency.performances().stream()
                        .map(performance -> "- " + performance.description()
                                + (performance.page() != null ? " (p. " + performance.page() + ")" : "")
                                + (performance.requiresConcreteMaterial() ? " [exige material concreto]" : ""))
                        .collect(Collectors.joining("\n"))).append('\n');
            }
        }
        if (!context.criteria().isEmpty()) {
            prompt.append("\nCriterios de evaluación:\n");
            context.criteria().forEach(criterion -> prompt.append("- ").append(criterion).append('\n'));
        }
        if (!context.didacticSteps().isEmpty()) {
            prompt.append("\nPasos didácticos de la institución para el desarrollo, en orden "
                    + "(usa su número en \"paso\"):\n");
            IntStream.range(0, context.didacticSteps().size()).forEach(index ->
                    prompt.append(index + 1).append(". ").append(context.didacticSteps().get(index).name())
                            .append('\n'));
        }
        if (context.classroom() != null && !context.classroom().isBlank()) {
            prompt.append("\nLo que la docente cuenta de su aula y su comunidad:\n")
                    .append(context.classroom().trim()).append('\n');
        }
        if (!context.currentDraft().isEmpty()) {
            prompt.append("\nBorrador vigente de esta sesión. Conserva lo que las indicaciones no piden cambiar:\n");
            context.currentDraft().forEach(activity -> prompt.append("- ").append(activity).append('\n'));
        }
        if (!context.indications().isEmpty()) {
            prompt.append("\nIndicaciones de la docente para este borrador:\n");
            context.indications().forEach(indication -> prompt.append("- ").append(indication).append('\n'));
        }
        if (!context.corrections().isEmpty()) {
            prompt.append("\nCorrige esto del intento anterior:\n");
            context.corrections().forEach(correction -> prompt.append("- ").append(correction).append('\n'));
        }
        return prompt.toString();
    }
}
