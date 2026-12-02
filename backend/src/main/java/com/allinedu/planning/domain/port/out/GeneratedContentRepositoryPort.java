package com.allinedu.planning.domain.port.out;

import com.allinedu.planning.domain.model.GeneratedContent;

public interface GeneratedContentRepositoryPort {

    void replaceWithGenerated(Long sessionId, Long unitId, GeneratedContent content);
}
