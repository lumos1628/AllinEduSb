package com.allinedu.drafting.infrastructure.adapter.out.persistence;

import com.allinedu.drafting.domain.model.GeneratedDraft;
import com.allinedu.drafting.domain.model.WovenDraft;
import com.allinedu.drafting.domain.port.out.DraftRepositoryPort;
import com.allinedu.drafting.domain.port.out.DraftSavePort;
import com.allinedu.planning.domain.model.GeneratedContent;
import com.allinedu.planning.domain.port.in.GeneratedContentUseCase;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * La transacción cruza módulos: el contenido de la sesión se guarda en planning y la
 * generación con sus nudos en drafting. Si falla cualquiera de los dos, no queda nada.
 * Es posible porque es un monolito; entre microservicios haría falta una saga.
 */
@Component
class DraftSaveAdapter implements DraftSavePort {

    private final GeneratedContentUseCase generatedContent;
    private final DraftRepositoryPort repository;

    DraftSaveAdapter(GeneratedContentUseCase generatedContent, DraftRepositoryPort repository) {
        this.generatedContent = generatedContent;
        this.repository = repository;
    }

    @Override
    @Transactional
    public void save(Long sessionId, Long unitId, Long teacherId, WovenDraft woven) {
        generatedContent.replaceWithGenerated(sessionId, unitId, contentOf(woven));
        repository.saveGenerationAndKnots(sessionId, teacherId, woven);
    }

    private static GeneratedContent contentOf(WovenDraft woven) {
        GeneratedDraft draft = woven.draft();
        List<GeneratedContent.Activity> activities = new ArrayList<>();
        for (int i = 0; i < draft.activities().size(); i++) {
            GeneratedDraft.Activity activity = draft.activities().get(i);
            Long stepId = i < woven.stepIds().size() ? woven.stepIds().get(i) : null;
            activities.add(new GeneratedContent.Activity(activity.moment(), activity.title(),
                    activity.instructions(), activity.minutes(), stepId));
        }
        List<GeneratedContent.Dua> dua = draft.dua().stream()
                .map(item -> new GeneratedContent.Dua(item.principle(), item.text()))
                .toList();
        List<GeneratedContent.Material> materials = draft.materials().stream()
                .map(item -> new GeneratedContent.Material(item.name(), item.quantity(), item.required()))
                .toList();
        return new GeneratedContent(draft.evidence(), activities, dua, materials,
                woven.concreteMaterialSourceId());
    }
}
