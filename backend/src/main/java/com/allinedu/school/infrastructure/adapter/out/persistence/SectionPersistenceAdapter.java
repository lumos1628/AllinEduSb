package com.allinedu.school.infrastructure.adapter.out.persistence;

import com.allinedu.school.domain.model.Section;
import com.allinedu.school.domain.port.out.SectionRepositoryPort;
import com.allinedu.school.infrastructure.adapter.out.persistence.entity.SeccionEntity;
import com.allinedu.school.infrastructure.adapter.out.persistence.repository.AsignacionDocenteJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class SectionPersistenceAdapter implements SectionRepositoryPort {

    private final AsignacionDocenteJpaRepository asignaciones;

    SectionPersistenceAdapter(AsignacionDocenteJpaRepository asignaciones) {
        this.asignaciones = asignaciones;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Section> findByTeacherId(Long teacherId) {
        return asignaciones.findByCuentaUsuarioIdAndVigenteHastaIsNullOrderBySeccionIdAsc(teacherId).stream()
                .map(asignacion -> toDomain(asignacion.getSeccion()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Section> findAssignedToTeacher(Long teacherId, Long sectionId) {
        return asignaciones.findFirstByCuentaUsuarioIdAndSeccionIdAndVigenteHastaIsNull(teacherId, sectionId)
                .map(asignacion -> toDomain(asignacion.getSeccion()));
    }

    private static Section toDomain(SeccionEntity seccion) {
        return new Section(
                seccion.getId(),
                seccion.getNombre(),
                seccion.getGrado().getNombre(),
                seccion.getGrado().getCodigo());
    }
}
