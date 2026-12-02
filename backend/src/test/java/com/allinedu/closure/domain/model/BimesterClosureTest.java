package com.allinedu.closure.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class BimesterClosureTest {

    @Test
    void solo_b_y_c_exigen_conclusion_en_primaria() {
        assertThat(AchievementLevel.B.requiresConclusionInPrimary()).isTrue();
        assertThat(AchievementLevel.C.requiresConclusionInPrimary()).isTrue();
        assertThat(AchievementLevel.A.requiresConclusionInPrimary()).isFalse();
        assertThat(AchievementLevel.AD.requiresConclusionInPrimary()).isFalse();
    }

    @Test
    void una_nota_b_sin_conclusion_o_sin_recomendacion_esta_pendiente() {
        assertThat(mark("B", null, null).missingConclusion()).isTrue();
        assertThat(mark("B", "Conclusión", null).missingConclusion()).isTrue();
        assertThat(mark("B", null, "Recomendación").missingConclusion()).isTrue();
        assertThat(mark("B", "Conclusión", "Recomendación").missingConclusion()).isFalse();
    }

    @Test
    void una_nota_a_no_esta_pendiente_aunque_no_tenga_textos() {
        assertThat(mark("A", null, null).missingConclusion()).isFalse();
        assertThat(mark("AD", null, null).missingConclusion()).isFalse();
    }

    @Test
    void el_cierre_cuenta_todas_las_notas_pendientes() {
        var closure = new BimesterClosure(
                new BimesterClosure.Period(3L, "III bimestre", LocalDate.of(2026, 8, 10),
                        LocalDate.of(2026, 10, 9)),
                List.of(new BimesterClosure.Competency(20L, "Matemática")),
                List.of(new BimesterClosure.StudentMarks(100L, "Ana", "E-1",
                                List.of(mark("B", null, null))),
                        new BimesterClosure.StudentMarks(101L, "Luis", "E-2",
                                List.of(mark("C", "Conclusión", null), mark("A", null, null)))));

        assertThat(closure.pendingConclusions()).isEqualTo(2);
    }

    private static BimesterClosure.Mark mark(String level, String conclusion, String recommendation) {
        return new BimesterClosure.Mark(20L, level, null, conclusion, recommendation);
    }
}
