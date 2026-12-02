package com.allinedu.planning.application;

import com.allinedu.planning.domain.model.GeneratedContent;
import com.allinedu.planning.domain.port.in.GeneratedContentUseCase;
import com.allinedu.planning.domain.port.out.GeneratedContentRepositoryPort;

public class GeneratedContentService implements GeneratedContentUseCase {

    private final GeneratedContentRepositoryPort repository;

    public GeneratedContentService(GeneratedContentRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public void replaceWithGenerated(Long sessionId, Long unitId, GeneratedContent content) {
        repository.replaceWithGenerated(sessionId, unitId, content);
    }
}
