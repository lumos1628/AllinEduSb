package com.allinedu.drafting.infrastructure.adapter.out.llm;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.drafting.domain.model.GeneratedDraft;
import org.junit.jupiter.api.Test;

class DraftJsonParserTest {

    @Test
    void leeLaSesionCompletaConPasosDuaMaterialesYSupuestos() {
        String json = """
                {"evidencia": "Ficha resuelta",
                 "actividades": [
                   {"momento": "INICIO", "titulo": "Propósito", "instrucciones": "Se comunican los criterios.", "minutos": 15, "paso": 0},
                   {"momento": "DESARROLLO", "titulo": "Reparto", "instrucciones": "Reparten en la feria.", "minutos": 75, "paso": 2}],
                 "dua": {"representacion": "Con tiras.", "accion_expresion": "Oral o escrito.", "compromiso": " "},
                 "materiales": [{"nombre": "Tiras de papel", "cantidad": 26, "obligatorio": true}],
                 "supuestos": [{"supuesto": "Hay una feria cerca", "frase": "en la feria"}]}
                """;

        GeneratedDraft draft = DraftJsonParser.parse(json, "gemini-x");

        assertThat(draft.isUsable()).isTrue();
        assertThat(draft.activities().get(0).step()).isNull();
        assertThat(draft.activities().get(1).step()).isEqualTo(2);
        assertThat(draft.totalMinutes()).isEqualTo(90);
        assertThat(draft.dua().get(0).text()).isEqualTo("Con tiras.");
        assertThat(draft.dua().get(2).text()).isNull();
        assertThat(draft.materials().get(0).required()).isTrue();
        assertThat(draft.assumptions().get(0).phrase()).isEqualTo("en la feria");
        assertThat(draft.model()).isEqualTo("gemini-x");
        assertThat(draft.promptVersion()).isEqualTo(TelarPrompt.PROMPT_VERSION);
    }

    @Test
    void unJsonSinActividadesProduceUnBorradorInutilizable() {
        GeneratedDraft draft = DraftJsonParser.parse("{}", "gemini-x");

        assertThat(draft.isUsable()).isFalse();
        assertThat(draft.activities()).isEmpty();
    }
}
