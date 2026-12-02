package com.allinedu.drafting.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.DraftJob;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.model.Knot;
import com.allinedu.drafting.domain.model.WovenDraft;
import com.allinedu.drafting.domain.port.out.BackgroundTaskPort;
import com.allinedu.drafting.domain.port.out.DraftJobStorePort;
import com.allinedu.drafting.domain.port.out.DraftRepositoryPort;
import com.allinedu.drafting.domain.port.out.DraftSavePort;
import com.allinedu.drafting.domain.port.out.PlanningSessionPort;
import com.allinedu.drafting.domain.port.out.SessionDraftGeneratorPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class DraftServiceTest {

    private static final long TEACHER = 7L;
    private static final long SESSION = 5L;
    private static final long UNIT = 1L;

    private static final DraftContext CONTEXT = new DraftContext("4.º de primaria", List.of("Matemática"),
            "Repartimos", null, null, "¿Cuánto costó?", null, 90, List.of(), List.of(), List.of(), List.of(),
            "", List.of(), List.of(), List.of());

    @Test
    void guardaElBorradorGeneradoSinAprobar() {
        Env env = new Env();

        env.service().generateDraft(TEACHER, SESSION, null);

        assertThat(env.saved).isNotNull();
        assertThat(env.saved.attempts()).isEqualTo(1);
        assertThat(env.saved.knots()).isEmpty();
        assertThat(env.saved.draft().activities()).isNotEmpty();
    }

    @Test
    void noPisaLoQueEscribioElDocente() {
        Env env = new Env();
        env.session = new PlanningSessionPort.SessionSnapshot(SESSION, UNIT, true,
                List.of(new PlanningSessionPort.Activity("INICIO", null, "Saludo", 5)), List.of());

        assertThatThrownBy(() -> env.service().generateDraft(TEACHER, SESSION, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Ya escribiste parte de esta sesión. Para no perder lo tuyo, "
                        + "cámbiala desde «Editar la sesión».");
        assertThat(env.generatorCalls.get()).isZero();
    }

    @Test
    void rehaceElBorradorConLasRespuestasDelDocente() {
        Env env = new Env();
        var changed = new Knot(3L, Knot.ASSUMPTION, "Supuse que hay un mercado cerca.", null, Knot.CHANGE,
                "Hay una feria los domingos");
        env.session = new PlanningSessionPort.SessionSnapshot(SESSION, UNIT, false,
                List.of(new PlanningSessionPort.Activity("DESARROLLO", null, "Van al mercado.", 90)),
                List.of(changed));

        env.service().generateDraft(TEACHER, SESSION, "Que sea más corta");

        assertThat(env.capturedContext.currentDraft())
                .containsExactly("[DESARROLLO] Van al mercado. (90 min)");
        assertThat(env.capturedContext.indications()).hasSize(2);
        assertThat(env.capturedContext.indications().get(0)).contains("Hay una feria los domingos");
        assertThat(env.capturedContext.indications().get(1)).isEqualTo("Que sea más corta");
    }

    @Test
    void siLasReglasEncuentranAlgoPideUnSegundoIntentoYSeQuedaConElMejor() {
        Env env = new Env();
        env.drafts.add(draft(60, 40));
        env.drafts.add(draft(50, 40));

        env.service().generateDraft(TEACHER, SESSION, null);

        assertThat(env.generatorCalls.get()).isEqualTo(2);
        assertThat(env.saved.attempts()).isEqualTo(2);
        assertThat(env.saved.draft().totalMinutes()).isEqualTo(90);
        assertThat(env.saved.knots()).isEmpty();
    }

    @Test
    void siElSegundoIntentoNoMejoraGuardaElPrimeroConSusNudos() {
        Env env = new Env();
        env.drafts.add(draft(60, 40));
        env.drafts.add(new GeneratorUnavailableException("ocupado"));

        env.service().generateDraft(TEACHER, SESSION, null);

        assertThat(env.saved.draft().totalMinutes()).isEqualTo(100);
        assertThat(env.saved.knots().get(0).type()).isEqualTo(Knot.MINUTES);
    }

    @Test
    void noLlamaAlGeneradorParaUnaUnidadAjena() {
        Env env = new Env();
        env.unitAccess = false;

        assertThatThrownBy(() -> env.service().generateDraft(TEACHER, SESSION, null))
                .isInstanceOf(NotFoundException.class);
        assertThat(env.generatorCalls.get()).isZero();
    }

    @Test
    void sinClaveConfiguradaAvisaEnVezDeFallar() {
        Env env = new Env();
        env.available = false;

        assertThatThrownBy(() -> env.service().generateDraft(TEACHER, SESSION, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La generación de borradores no está configurada en el servidor.");
    }

    @Test
    void unBorradorConMomentosInvalidosNoSeGuarda() {
        Env env = new Env();
        env.drafts.add(new GeneratedDraft(null,
                List.of(new GeneratedDraft.Activity("RECREO", null, "Jugar", 10, null)),
                List.of(), List.of(), List.of(), "modelo", "v"));

        assertThatThrownBy(() -> env.service().generateDraft(TEACHER, SESSION, null))
                .isInstanceOf(GeneratorUnavailableException.class)
                .hasMessage("El borrador llegó incompleto. Intenta de nuevo.");
        assertThat(env.saved).isNull();
    }

    @Test
    void preparaLaUnidadSesionPorSesionYSigueSiUnaFalla() {
        Env env = new Env();
        env.pending = new ArrayList<>(List.of(5L, 6L));
        env.drafts.add(new GeneratorUnavailableException("ocupado"));
        env.drafts.add(draft(90));

        DraftJob job = env.service().prepareUnit(TEACHER, UNIT);

        assertThat(job.running()).isFalse();
        assertThat(job.total()).isEqualTo(2);
        assertThat(job.done()).isEqualTo(1);
        assertThat(job.failed()).isEqualTo(1);
        assertThat(env.savedSessions).containsExactly(6L);
    }

    @Test
    void noPreparaUnaUnidadAjena() {
        Env env = new Env();
        env.unitAccess = false;

        assertThatThrownBy(() -> env.service().prepareUnit(TEACHER, UNIT))
                .isInstanceOf(NotFoundException.class);
        assertThat(env.generatorCalls.get()).isZero();
    }

    @Test
    void cambialoConRecordarloQuedaEnMiAula() {
        Env env = new Env();
        env.classroom = "Tenemos regletas.";

        env.service().answerKnot(TEACHER, SESSION, 3L, Knot.CHANGE, " Hay una feria los domingos ", true);

        assertThat(env.classroomSaved).isEqualTo("Tenemos regletas.\nHay una feria los domingos");
    }

    @Test
    void unaRespuestaQueNoEsEstaBienNiCambialoNoSeGuarda() {
        Env env = new Env();

        assertThatThrownBy(() -> env.service().answerKnot(TEACHER, SESSION, 3L, "QUIZAS", null, false))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Responde «Está bien» o «Cámbialo».");
        assertThat(env.knotAnswered).isFalse();
    }

    @Test
    void unNudoDeUnBorradorAnteriorYaNoSeResponde() {
        Env env = new Env();
        env.knotAnswer = false;

        assertThatThrownBy(() -> env.service().answerKnot(TEACHER, SESSION, 3L, Knot.ACCEPTED, "", false))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Esa pregunta ya no está vigente: el borrador cambió.");
    }

    private static GeneratedDraft draft(int... minutes) {
        var activities = java.util.Arrays.stream(minutes)
                .mapToObj(minute -> new GeneratedDraft.Activity("DESARROLLO", null,
                        "Resuelven en grupos.", minute, null))
                .toList();
        return new GeneratedDraft("Ficha resuelta", activities, List.of(), List.of(), List.of(),
                "modelo", "v");
    }

    /** Pequeño entorno con puertos falsos hechos con lambdas o clases anónimas. */
    private static final class Env {
        private PlanningSessionPort.SessionSnapshot session = new PlanningSessionPort.SessionSnapshot(
                SESSION, UNIT, false, List.of(), List.of());
        private boolean unitAccess = true;
        private boolean available = true;
        private boolean knotAnswer = true;
        private List<Long> pending = new ArrayList<>();
        private final Deque<Object> drafts = new ArrayDeque<>();
        private String classroom = "";
        private final AtomicInteger generatorCalls = new AtomicInteger();
        private DraftContext capturedContext;
        private WovenDraft saved;
        private final List<Long> savedSessions = new ArrayList<>();
        private String classroomSaved;
        private boolean knotAnswered;

        private DraftService service() {
            DraftRepositoryPort repository = new DraftRepositoryPort() {
                @Override
                public Optional<DraftContext> findDraftContext(Long sessionId, Long teacherId) {
                    return Optional.of(CONTEXT);
                }

                @Override
                public List<Long> findSessionsWithoutSequence(Long unitId) {
                    return List.copyOf(pending);
                }

                @Override
                public boolean answerKnot(Long sessionId, Long knotId, String state, String answer,
                                          Long teacherId) {
                    knotAnswered = true;
                    return knotAnswer;
                }

                @Override
                public String findClassroom(Long teacherId) {
                    return classroom;
                }

                @Override
                public void saveClassroom(Long teacherId, String text) {
                    classroom = text;
                    classroomSaved = text;
                }

                @Override
                public void saveGenerationAndKnots(Long sessionId, Long teacherId, WovenDraft woven) {
                    throw new AssertionError("El service no debe guardar directamente; usa DraftSavePort");
                }
            };
            DraftSavePort savePort = (sessionId, unitId, teacherId, woven) -> {
                saved = woven;
                savedSessions.add(sessionId);
                if (pending != null) {
                    pending = new ArrayList<>(pending);
                    pending.remove(sessionId);
                }
            };
            SessionDraftGeneratorPort generator = new SessionDraftGeneratorPort() {
                @Override
                public boolean isAvailable() {
                    return available;
                }

                @Override
                public GeneratedDraft generate(DraftContext context) {
                    generatorCalls.incrementAndGet();
                    capturedContext = context;
                    Object next = drafts.isEmpty() ? draft(90) : drafts.removeFirst();
                    if (next instanceof RuntimeException error) {
                        throw error;
                    }
                    return (GeneratedDraft) next;
                }
            };
            PlanningSessionPort planning = new PlanningSessionPort() {
                @Override
                public SessionSnapshot session(Long teacherId, Long sessionId) {
                    if (!unitAccess) {
                        throw new NotFoundException("Unidad no encontrada o no asignada");
                    }
                    return session;
                }

                @Override
                public void requireUnitAccess(Long teacherId, Long unitId) {
                    if (!unitAccess) {
                        throw new NotFoundException("Unidad no encontrada o no asignada");
                    }
                }
            };
            return new DraftService(repository, savePort, generator, new FakeJobStore(),
                    Runnable::run, planning);
        }
    }

    /** Estado en memoria equivalente al adaptador real, para probar el lote sin Spring. */
    private static final class FakeJobStore implements DraftJobStorePort {
        private final Map<Long, State> jobs = new HashMap<>();

        @Override
        public boolean running(Long unitId) {
            State state = jobs.get(unitId);
            return state != null && state.running;
        }

        @Override
        public boolean startIfIdle(Long unitId, int total) {
            State current = jobs.get(unitId);
            if (current != null && current.running) {
                return false;
            }
            jobs.put(unitId, new State(total));
            return true;
        }

        @Override
        public void markCurrent(Long unitId, Long sessionId) {
            jobs.get(unitId).current = sessionId;
        }

        @Override
        public void markDone(Long unitId) {
            jobs.get(unitId).done++;
        }

        @Override
        public void markFailed(Long unitId) {
            jobs.get(unitId).failed++;
        }

        @Override
        public void finish(Long unitId) {
            State state = jobs.get(unitId);
            state.current = null;
            state.running = false;
        }

        @Override
        public DraftJob snapshot(Long unitId, int pending) {
            State state = jobs.get(unitId);
            return state == null ? DraftJob.idle(pending)
                    : new DraftJob(state.running, state.total, state.done, state.failed, state.current, pending);
        }

        private static final class State {
            private final int total;
            private int done;
            private int failed;
            private Long current;
            private boolean running = true;

            private State(int total) {
                this.total = total;
            }
        }
    }
}
