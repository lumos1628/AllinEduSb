package com.allinedu.closure.domain.port.out;

import com.allinedu.closure.domain.model.AchievementLevel;
import com.allinedu.closure.domain.model.BimesterClosure;
import java.time.Instant;
import java.util.Optional;

public interface ClosureRepositoryPort {

    Optional<BimesterClosure> findOpenClosure(Long sectionId);

    void saveMark(Long enrollmentId, Long competencyId, Long periodId, AchievementLevel level,
                  String conclusion, String recommendation, Long teacherId, Instant registeredAt);
}
