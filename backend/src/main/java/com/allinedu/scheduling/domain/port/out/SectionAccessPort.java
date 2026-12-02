package com.allinedu.scheduling.domain.port.out;

public interface SectionAccessPort {

    void requireAssigned(Long teacherId, Long sectionId);
}
