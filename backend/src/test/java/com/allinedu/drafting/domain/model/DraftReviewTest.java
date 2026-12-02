package com.allinedu.drafting.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class DraftReviewTest {

    private static final List<DraftContext.Step> STEPS = List.of(
            new DraftContext.Step(11L, "Familiarización con el problema"),
            new DraftContext.Step(12L, "Búsqueda de estrategias"),
            new DraftContext.Step(13L, "Formalización"));

    private static DraftContext context(List<String> criteria, List<DraftContext.Step> steps, boolean concrete) {
        var performance = new DraftContext.Performance(40L, "Representa fracciones con material concreto.",
                "238", concrete);
        return new DraftContext("4.º de primaria", List.of("Matemática"), "Repartimos", null, null,
                "Fracciones", null, 90,
                List.of(new DraftContext.Competency("Resuelve problemas de cantidad", List.of(),
                        List.of(performance))),
                criteria, steps, List.of(), "", List.of(), List.of(), List.of());
    }

    private static GeneratedDraft.Activity act(String moment, String instructions, int minutes, Integer step) {
        return new GeneratedDraft.Activity(moment, null, instructions, minutes, step);
    }

    private static GeneratedDraft draft(List<GeneratedDraft.Activity> activities,
                                         List<GeneratedDraft.Material> materials,
                                         List<GeneratedDraft.Assumption> assumptions) {
        return new GeneratedDraft("Ficha", activities, List.of(), materials, assumptions, "m", "v");
    }

    private static final List<GeneratedDraft.Activity> GOOD = List.of(
            act("INICIO", "Se comunican el propósito y los criterios de evaluación.", 15, null),
            act("DESARROLLO", "Leen el problema del reparto.", 20, 1),
            act("DESARROLLO", "Prueban repartir con tiras de papel.", 25, 2),
            act("DESARROLLO", "Escriben la fracción de cada parte.", 15, 3),
            act("CIERRE", "Comentan qué aprendieron.", 15, null));

    private static final List<GeneratedDraft.Material> STRIPS = List.of(
            new GeneratedDraft.Material("Tiras de papel", 26, true));

    @Test
    void unBorradorQueCumpleNoTieneNudos() {
        var context = context(List.of("Representa el reparto"), STEPS, true);

        assertThat(DraftReview.knotsOf(context, draft(GOOD, STRIPS, List.of()))).isEmpty();
        assertThat(DraftReview.corrections(context, draft(GOOD, STRIPS, List.of()))).isEmpty();
    }

    @Test
    void minutosQueNoCuadranConLaClase() {
        var context = context(List.of(), List.of(), false);
        var draft = draft(List.of(act("INICIO", "Saludo.", 60, null), act("CIERRE", "Cierre.", 45, null)),
                List.of(), List.of());

        Knot knot = DraftReview.knotsOf(context, draft).get(0);

        assertThat(knot.type()).isEqualTo(Knot.MINUTES);
        assertThat(knot.question()).contains("105 minutos").contains("90");
        assertThat(DraftReview.corrections(context, draft).get(0)).contains("exactamente 90");
    }

    @Test
    void unPasoDeLaInstitucionQueFalta() {
        var context = context(List.of(), STEPS, false);
        var draft = draft(List.of(
                act("DESARROLLO", "Leen el problema.", 45, 1),
                act("DESARROLLO", "Formalizan.", 45, 3)), List.of(), List.of());

        List<Knot> knots = DraftReview.knotsOf(context, draft);

        assertThat(knots.get(0).type()).isEqualTo(Knot.STEPS);
        assertThat(knots.get(0).question()).contains("«Búsqueda de estrategias»");
    }

    @Test
    void pasosEnOtroOrden() {
        var context = context(List.of(), STEPS, false);
        var draft = draft(List.of(
                act("DESARROLLO", "Formalizan.", 30, 3),
                act("DESARROLLO", "Leen el problema.", 30, 1),
                act("DESARROLLO", "Prueban.", 30, 2)), List.of(), List.of());

        Knot knot = DraftReview.knotsOf(context, draft).get(0);

        assertThat(knot.type()).isEqualTo(Knot.STEPS);
        assertThat(knot.question()).contains("otro orden");
    }

    @Test
    void losCriteriosNoSeComunicanAlEmpezar() {
        var context = context(List.of("Explica cómo comprobó"), List.of(), false);
        var draft = draft(List.of(act("INICIO", "Saludo y oración.", 15, null),
                act("DESARROLLO", "Trabajan.", 75, null)), List.of(), List.of());

        assertThat(DraftReview.knotsOf(context, draft).get(0).type()).isEqualTo(Knot.CRITERIA);
    }

    @Test
    void elDesempenoPideMaterialConcretoYNoHay() {
        var context = context(List.of(), List.of(), true);
        var draft = draft(List.of(act("DESARROLLO", "Resuelven en el cuaderno.", 90, null)),
                List.of(), List.of());

        Knot knot = DraftReview.knotsOf(context, draft).get(0);

        assertThat(knot.type()).isEqualTo(Knot.MATERIAL);
        assertThat(knot.question()).contains("p. 238");
    }

    @Test
    void losSupuestosSeVuelvenPreguntasYSoloSeSenalaUnaFraseQueExiste() {
        var context = context(List.of(), List.of(), false);
        var draft = draft(List.of(act("DESARROLLO",
                        "Recuerdan lo que vieron en el mercado de abastos.", 90, null)), List.of(),
                List.of(new GeneratedDraft.Assumption("Hay un mercado de abastos cerca",
                                "el mercado de abastos"),
                        new GeneratedDraft.Assumption("Las familias tienen balanza", "una balanza de cocina"),
                        new GeneratedDraft.Assumption("Hay patio", null),
                        new GeneratedDraft.Assumption("Hay biblioteca", null)));

        List<Knot> knots = DraftReview.knotsOf(context, draft);

        assertThat(knots).hasSize(3);
        assertThat(knots.get(0).question()).isEqualTo("Supuse que hay un mercado de abastos cerca.");
        assertThat(knots.get(0).fragment()).isEqualTo("el mercado de abastos");
        assertThat(knots.get(1).fragment()).isNull();
        assertThat(DraftReview.corrections(context, draft)).isEmpty();
    }

    @Test
    void noPreguntaLoQueElDocenteYaContoEnMiAula() {
        String classroom = "Los domingos hay una feria en la losa deportiva. Hacemos las tiras con papel.";

        assertThat(DraftReview.alreadyKnown(
                "La losa deportiva es el lugar donde se realiza la feria dominical", classroom)).isTrue();
        assertThat(DraftReview.alreadyKnown("Hay una feria en la losa deportiva los domingos",
                classroom)).isTrue();
        assertThat(DraftReview.alreadyKnown("Existe una lista de precios de dos puestos de la feria",
                classroom)).isFalse();
        assertThat(DraftReview.alreadyKnown("Las ollas de la feria son del mismo tamaño", classroom)).isFalse();
        assertThat(DraftReview.alreadyKnown("Hay una feria los domingos", "")).isFalse();
    }

    @Test
    void unSupuestoQueEmpiezaConSeAsumeNoSeRepite() {
        var context = context(List.of(), List.of(), false);
        var draft = draft(List.of(act("DESARROLLO", "Usan tiras.", 90, null)), List.of(),
                List.of(new GeneratedDraft.Assumption("Se asume que el aula tiene tiras de fracciones", null)));

        assertThat(DraftReview.knotsOf(context, draft).get(0).question())
                .isEqualTo("Supuse que el aula tiene tiras de fracciones.");
    }
}
