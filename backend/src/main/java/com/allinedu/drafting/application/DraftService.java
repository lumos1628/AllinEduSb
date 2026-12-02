package com.allinedu.drafting.application;

import com.allinedu.drafting.domain.model.DraftContext;
import com.allinedu.drafting.domain.model.DraftJob;
import com.allinedu.drafting.domain.model.DraftReview;
import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.model.Knot;
import com.allinedu.drafting.domain.model.WovenDraft;
import com.allinedu.drafting.domain.port.in.DraftUseCase;
import com.allinedu.drafting.domain.port.out.BackgroundTaskPort;
import com.allinedu.drafting.domain.port.out.DraftJobStorePort;
import com.allinedu.drafting.domain.port.out.DraftRepositoryPort;
import com.allinedu.drafting.domain.port.out.DraftSavePort;
import com.allinedu.drafting.domain.port.out.PlanningSessionPort;
import com.allinedu.drafting.domain.port.out.SessionDraftGeneratorPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.GeneratorUnavailableException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El telar. Java puro: sin TaskExecutor, sin TransactionOperations y sin @Transactional.
 * La generación (segundos) queda fuera de la transacción; el guardado atómico vive en
 * DraftSaveAdapter.
 */
public class DraftService implements DraftUseCase {

    static final int CLASSROOM_MAX = 2000;

    private static final Logger log = LoggerFactory.getLogger(DraftService.class);

    private final DraftRepositoryPort repository;
    private final DraftSavePort savePort;
    private final SessionDraftGeneratorPort generator;
    private final DraftJobStorePort jobs;
    private final BackgroundTaskPort background;
    private final PlanningSessionPort planning;

    public DraftService(DraftRepositoryPort repository, DraftSavePort savePort, SessionDraftGeneratorPort generator,
                        DraftJobStorePort jobs, BackgroundTaskPort background, PlanningSessionPort planning) {
        this.repository = repository;
        this.savePort = savePort;
        this.generator = generator;
        this.jobs = jobs;
        this.background = background;
        this.planning = planning;
    }

    // Sin @Transactional a propósito: la llamada al generador tarda segundos y no
    // debe retener una conexión a la base; solo el guardado va en transacción.
    @Override
    public void generateDraft(Long teacherId, Long sessionId, String indications) {
        PlanningSessionPort.SessionSnapshot session = planning.session(teacherId, sessionId);
        if (session.teacherWrote()) {
            throw new BusinessRuleException(
                    "Ya escribiste parte de esta sesión. Para no perder lo tuyo, cámbiala desde «Editar la sesión».");
        }
        requireGenerator();
        if (jobs.running(session.unitId())) {
            throw new BusinessRuleException("Se están preparando las sesiones de esta unidad. Espera a que termine.");
        }

        List<String> requested = new ArrayList<>(session.knots().stream()
                .filter(knot -> Knot.CHANGE.equals(knot.state()))
                .map(Knot::asIndication)
                .toList());
        if (indications != null && !indications.isBlank()) {
            requested.add(indications.trim());
        }

        // Al rehacer, el generador ve el borrador vigente: así cambia lo pedido y conserva lo demás.
        List<String> current = session.activities().stream()
                .map(activity -> "[" + activity.moment() + "] "
                        + (activity.title() != null ? activity.title() + ": " : "")
                        + activity.instructions()
                        + (activity.minutes() != null ? " (" + activity.minutes() + " min)" : ""))
                .toList();

        weaveAndSave(sessionId, session.unitId(), teacherId, requested, current);
    }

    @Override
    public DraftJob prepareUnit(Long teacherId, Long unitId) {
        planning.requireUnitAccess(teacherId, unitId);
        requireGenerator();
        int pending = repository.findSessionsWithoutSequence(unitId).size();
        if (jobs.running(unitId)) {
            return jobs.snapshot(unitId, pending);
        }
        List<Long> sessionIds = repository.findSessionsWithoutSequence(unitId);
        if (sessionIds.isEmpty()) {
            return new DraftJob(false, 0, 0, 0, null, 0);
        }
        if (jobs.startIfIdle(unitId, sessionIds.size())) {
            background.run(() -> run(unitId, sessionIds, teacherId));
        }
        return jobs.snapshot(unitId, repository.findSessionsWithoutSequence(unitId).size());
    }

    @Override
    public DraftJob getUnitJob(Long teacherId, Long unitId) {
        planning.requireUnitAccess(teacherId, unitId);
        int pending = repository.findSessionsWithoutSequence(unitId).size();
        return jobs.snapshot(unitId, pending);
    }

    @Override
    public void answerKnot(Long teacherId, Long sessionId, Long knotId, String answer, String text, boolean remember) {
        planning.session(teacherId, sessionId);
        if (!Knot.ANSWERS.contains(answer)) {
            throw new BusinessRuleException("Responde «Está bien» o «Cámbialo».");
        }
        String trimmed = text == null || text.isBlank() ? null : text.trim();
        if (!repository.answerKnot(sessionId, knotId, answer, trimmed, teacherId)) {
            throw new NotFoundException("Esa pregunta ya no está vigente: el borrador cambió.");
        }
        if (remember && Knot.CHANGE.equals(answer) && trimmed != null) {
            String current = repository.findClassroom(teacherId);
            String merged = current.isBlank() ? trimmed : current.trim() + "\n" + trimmed;
            if (merged.length() > CLASSROOM_MAX) {
                throw new BusinessRuleException(
                        "«Mi aula» ya está llena. Resúmela en la unidad para poder agregar esto.");
            }
            repository.saveClassroom(teacherId, merged);
        }
    }

    @Override
    public String getClassroom(Long teacherId) {
        return repository.findClassroom(teacherId);
    }

    @Override
    public String saveClassroom(Long teacherId, String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.length() > CLASSROOM_MAX) {
            throw new BusinessRuleException("«Mi aula» admite hasta " + CLASSROOM_MAX + " caracteres.");
        }
        repository.saveClassroom(teacherId, trimmed);
        return trimmed;
    }

    // Una sesión a la vez y en orden: cada una ve a las anteriores, y el plan gratuito del
    // generador no recibe ráfagas. Si una falla, queda vacía y las demás siguen.
    private void run(Long unitId, List<Long> sessionIds, Long teacherId) {
        try {
            for (Long sessionId : sessionIds) {
                jobs.markCurrent(unitId, sessionId);
                try {
                    // El docente pudo escribirla mientras tanto: entonces no se toca.
                    if (repository.findSessionsWithoutSequence(unitId).contains(sessionId)) {
                        weaveAndSave(sessionId, unitId, teacherId, List.of(), List.of());
                    }
                    jobs.markDone(unitId);
                } catch (RuntimeException ex) {
                    jobs.markFailed(unitId);
                    log.warn("No se pudo preparar la sesión {} de la unidad {}: {}", sessionId, unitId,
                            ex.getMessage());
                }
            }
        } finally {
            jobs.finish(unitId);
        }
    }

    // Genera, revisa con las reglas fijas y, si encontraron algo, da un segundo intento con las
    // correcciones. Se queda con el que tenga menos problemas; lo que quede se vuelve nudo.
    private void weaveAndSave(Long sessionId, Long unitId, Long teacherId, List<String> indications,
                              List<String> currentDraft) {
        DraftContext context = repository.findDraftContext(sessionId, teacherId)
                .orElseThrow(() -> new NotFoundException("Sesión no encontrada"))
                .withIndications(indications)
                .withCurrentDraft(currentDraft);
        long start = System.nanoTime();

        GeneratedDraft draft = generator.generate(context);
        if (!draft.isUsable()) {
            throw new GeneratorUnavailableException("El borrador llegó incompleto. Intenta de nuevo.");
        }
        int attempts = 1;
        List<String> fixes = DraftReview.corrections(context, draft);
        if (!fixes.isEmpty()) {
            attempts = 2;
            try {
                GeneratedDraft second = generator.generate(context.withCorrections(fixes));
                if (second.isUsable() && DraftReview.corrections(context, second).size() < fixes.size()) {
                    draft = second;
                }
            } catch (GeneratorUnavailableException ex) {
                log.info("Sin segundo intento para la sesión {}: se guarda el primero con sus nudos", sessionId);
            }
        }

        WovenDraft woven = WovenDraft.of(context, draft, DraftReview.knotsOf(context, draft), attempts,
                (System.nanoTime() - start) / 1_000_000);
        savePort.save(sessionId, unitId, teacherId, woven);
    }

    private void requireGenerator() {
        if (!generator.isAvailable()) {
            throw new BusinessRuleException("La generación de borradores no está configurada en el servidor.");
        }
    }
}
