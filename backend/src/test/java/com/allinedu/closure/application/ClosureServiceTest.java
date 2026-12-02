package com.allinedu.closure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.closure.domain.model.AchievementLevel;
import com.allinedu.closure.domain.model.BimesterClosure;
import com.allinedu.closure.domain.model.MarkEntry;
import com.allinedu.closure.domain.port.out.ClosureRepositoryPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class ClosureServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 8L;
    private static final Instant AHORA = Instant.parse("2026-10-20T15:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneId.of("America/Lima"));

    private final AtomicReference<MarkEntry> guardada = new AtomicReference<>();
    private final AtomicReference<Instant> registradaAt = new AtomicReference<>();

    private static BimesterClosure closure() {
        return new BimesterClosure(
                new BimesterClosure.Period(3L, "III bimestre", LocalDate.of(2026, 8, 10),
                        LocalDate.of(2026, 10, 9)),
                List.of(new BimesterClosure.Competency(20L, "Resuelve problemas de cantidad")),
                List.of(new BimesterClosure.StudentMarks(100L, "Ana", "E-1",
                                List.of(new BimesterClosure.Mark(20L, "B", "C", null, null))),
                        new BimesterClosure.StudentMarks(101L, "Luis", "E-2",
                                List.of(new BimesterClosure.Mark(20L, "A", null, null, null)))));
    }

    @Test
    void cuenta_los_b_y_c_que_todavia_no_tienen_conclusion() {
        ClosureService service = service(Optional.of(closure()));

        BimesterClosure result = service.getClosure(DOCENTE, SECCION);

        assertThat(result.pendingConclusions()).isEqualTo(1);
        assertThat(result.students().get(0).marks().get(0).missingConclusion()).isTrue();
        assertThat(result.students().get(1).marks().get(0).missingConclusion()).isFalse();
    }

    @Test
    void con_b_o_c_exige_conclusion_y_recomendacion() {
        ClosureService service = service(Optional.of(closure()));

        assertThatThrownBy(() -> service.saveMark(DOCENTE, SECCION, new MarkEntry(100L, 20L,
                AchievementLevel.C, "Reconoce las partes con material.", "  ")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Con nivel C escribe la conclusión descriptiva y la recomendación "
                        + "(RVM N.º 048-2024-MINEDU).");
        assertThat(guardada.get()).isNull();
    }

    @Test
    void con_a_o_ad_no_exige_conclusion() {
        ClosureService service = service(Optional.of(closure()));

        service.saveMark(DOCENTE, SECCION, new MarkEntry(101L, 20L, AchievementLevel.AD, null, null));

        assertThat(guardada.get().level()).isEqualTo(AchievementLevel.AD);
        assertThat(guardada.get().conclusion()).isNull();
        assertThat(guardada.get().recommendation()).isNull();
        assertThat(registradaAt.get()).isEqualTo(AHORA);
    }

    @Test
    void guarda_el_nivel_que_eligio_el_docente_con_su_texto() {
        ClosureService service = service(Optional.of(closure()));

        service.saveMark(DOCENTE, SECCION, new MarkEntry(100L, 20L, AchievementLevel.B,
                " Compara con tiras. ", " Dos semanas más con material. "));

        assertThat(guardada.get().conclusion()).isEqualTo("Compara con tiras.");
        assertThat(guardada.get().recommendation()).isEqualTo("Dos semanas más con material.");
    }

    @Test
    void no_registra_niveles_de_estudiantes_de_otra_seccion() {
        ClosureService service = service(Optional.of(closure()));

        assertThatThrownBy(() -> service.saveMark(DOCENTE, SECCION,
                new MarkEntry(999L, 20L, AchievementLevel.A, null, null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("El estudiante no está en esta sección");
        assertThat(guardada.get()).isNull();
    }

    @Test
    void sin_bimestre_abierto_avisa_en_vez_de_fallar() {
        ClosureService service = service(Optional.empty());

        assertThatThrownBy(() -> service.getClosure(DOCENTE, SECCION))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("No hay un bimestre abierto para esta sección");
    }

    @Test
    void el_trim_convierte_una_conclusion_en_blanco_en_null_y_b_la_rechaza() {
        ClosureService service = service(Optional.of(closure()));

        assertThatThrownBy(() -> service.saveMark(DOCENTE, SECCION, new MarkEntry(100L, 20L,
                AchievementLevel.B, "   ", "Recomendación válida")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Con nivel B escribe la conclusión descriptiva y la recomendación "
                        + "(RVM N.º 048-2024-MINEDU).");
        assertThat(guardada.get()).isNull();
    }

    @Test
    void competencia_de_otro_periodo_responde_404() {
        ClosureService service = service(Optional.of(closure()));

        assertThatThrownBy(() -> service.saveMark(DOCENTE, SECCION,
                new MarkEntry(100L, 99L, AchievementLevel.A, null, null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("La competencia no se evalúa en este periodo");
    }

    private ClosureService service(Optional<BimesterClosure> closure) {
        ClosureRepositoryPort repository = new ClosureRepositoryPort() {
            @Override
            public Optional<BimesterClosure> findOpenClosure(Long sectionId) {
                return closure;
            }

            @Override
            public void saveMark(Long enrollmentId, Long competencyId, Long periodId, AchievementLevel level,
                                 String conclusion, String recommendation, Long teacherId, Instant registeredAt) {
                guardada.set(new MarkEntry(enrollmentId, competencyId, level, conclusion, recommendation));
                registradaAt.set(registeredAt);
            }
        };
        return new ClosureService((teacherId, sectionId) -> {
        }, repository, RELOJ);
    }
}
