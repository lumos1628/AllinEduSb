package com.allinedu.drafting.infrastructure.adapter.out.llm;

import com.allinedu.drafting.domain.model.GeneratedDraft;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Convierte el texto JSON que devuelve el gateway en el modelo del telar.
 * El sobre de Gemini (candidates/parts) ya lo quitó el gateway; aquí solo queda
 * el JSON del borrador.
 */
public final class DraftJsonParser {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private DraftJsonParser() {
    }

    public static GeneratedDraft parse(String text, String model) {
        JsonNode root = JSON.readTree(text);

        List<GeneratedDraft.Activity> activities = new ArrayList<>();
        for (JsonNode activity : root.path("actividades")) {
            int minutes = activity.path("minutos").asInt(0);
            int step = activity.path("paso").asInt(0);
            activities.add(new GeneratedDraft.Activity(
                    activity.path("momento").asString(),
                    blankToNull(activity.path("titulo").asString()),
                    activity.path("instrucciones").asString(),
                    minutes > 0 ? minutes : null,
                    step > 0 ? step : null));
        }

        JsonNode dua = root.path("dua");
        List<GeneratedDraft.Dua> principles = List.of(
                new GeneratedDraft.Dua("REPRESENTACION", blankToNull(dua.path("representacion").asString())),
                new GeneratedDraft.Dua("ACCION_EXPRESION", blankToNull(dua.path("accion_expresion").asString())),
                new GeneratedDraft.Dua("COMPROMISO", blankToNull(dua.path("compromiso").asString())));

        List<GeneratedDraft.Material> materials = new ArrayList<>();
        for (JsonNode material : root.path("materiales")) {
            int quantity = material.path("cantidad").asInt(0);
            materials.add(new GeneratedDraft.Material(blankToNull(material.path("nombre").asString()),
                    quantity > 0 ? quantity : null, material.path("obligatorio").asBoolean(false)));
        }

        List<GeneratedDraft.Assumption> assumptions = new ArrayList<>();
        for (JsonNode assumption : root.path("supuestos")) {
            assumptions.add(new GeneratedDraft.Assumption(blankToNull(assumption.path("supuesto").asString()),
                    blankToNull(assumption.path("frase").asString())));
        }

        return new GeneratedDraft(blankToNull(root.path("evidencia").asString()), activities, principles,
                materials, assumptions, model, TelarPrompt.PROMPT_VERSION);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
