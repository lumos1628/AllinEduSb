package com.allinedu.closure.application;

import com.allinedu.closure.domain.model.BimesterClosure;
import com.allinedu.closure.domain.model.MarkEntry;
import com.allinedu.closure.domain.port.in.ClosureUseCase;
import com.allinedu.closure.domain.port.out.ClosureRepositoryPort;
import com.allinedu.closure.domain.port.out.SectionAccessPort;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;

public class ClosureService implements ClosureUseCase {

    private final SectionAccessPort sections;
    private final ClosureRepositoryPort closures;
    private final Clock clock;

    public ClosureService(SectionAccessPort sections, ClosureRepositoryPort closures, Clock clock) {
        this.sections = sections;
        this.closures = closures;
        this.clock = clock;
    }

    @Override
    public BimesterClosure getClosure(Long teacherId, Long sectionId) {
        return openClosure(teacherId, sectionId);
    }

    @Override
    public BimesterClosure saveMark(Long teacherId, Long sectionId, MarkEntry mark) {
        BimesterClosure closure = openClosure(teacherId, sectionId);
        if (!closure.hasStudent(mark.enrollmentId())) {
            throw new NotFoundException("El estudiante no está en esta sección");
        }
        if (!closure.hasCompetency(mark.competencyId())) {
            throw new NotFoundException("La competencia no se evalúa en este periodo");
        }
        String conclusion = trimToNull(mark.conclusion());
        String recommendation = trimToNull(mark.recommendation());
        if (mark.level().requiresConclusionInPrimary() && (conclusion == null || recommendation == null)) {
            throw new BusinessRuleException("Con nivel " + mark.level()
                    + " escribe la conclusión descriptiva y la recomendación (RVM N.º 048-2024-MINEDU).");
        }

        closures.saveMark(mark.enrollmentId(), mark.competencyId(), closure.period().id(), mark.level(),
                conclusion, recommendation, teacherId, clock.instant());
        return closures.findOpenClosure(sectionId)
                .orElseThrow(() -> new NotFoundException("No hay un bimestre abierto para esta sección"));
    }

    private BimesterClosure openClosure(Long teacherId, Long sectionId) {
        sections.requireAssigned(teacherId, sectionId);
        return closures.findOpenClosure(sectionId)
                .orElseThrow(() -> new NotFoundException("No hay un bimestre abierto para esta sección"));
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
