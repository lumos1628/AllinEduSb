package com.allinedu.drafting.infrastructure.adapter.out.llm;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.drafting.domain.model.DraftContext;
import java.util.List;
import org.junit.jupiter.api.Test;

class TelarPromptTest {

    @Test
    void elPromptLlevaMiAulaLasIndicacionesYLosPasosNumerados() {
        var context = new DraftContext("4.º de primaria", List.of("Matemática"), "Repartimos", null, null,
                "Fracciones", null, 90,
                List.of(), List.of(), List.of(new DraftContext.Step(1L, "Familiarización")),
                List.of("Sesión 1: Contamos"), "Hay una feria los domingos.", List.of("Más corta"),
                List.of("Suma 90"), List.of("[DESARROLLO] Van a la feria (90 min)"));

        String prompt = TelarPrompt.prompt(context);

        assertThat(prompt).contains("1. Familiarización");
        assertThat(prompt).contains("Sesión 1: Contamos");
        assertThat(prompt).contains("Hay una feria los domingos.");
        assertThat(prompt).contains("- Más corta");
        assertThat(prompt).contains("- Suma 90");
        assertThat(prompt).contains("Conserva lo que las indicaciones no piden cambiar");
    }
}
