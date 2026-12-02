package com.allinedu.school.infrastructure.adapter.out.persistence;

import com.allinedu.school.domain.model.Student;
import com.allinedu.school.domain.port.out.StudentRepositoryPort;
import com.allinedu.school.infrastructure.adapter.out.persistence.entity.EstudianteEntity;
import com.allinedu.school.infrastructure.adapter.out.persistence.repository.UbicacionMatriculaJpaRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class StudentPersistenceAdapter implements StudentRepositoryPort {

    private final UbicacionMatriculaJpaRepository ubicaciones;

    StudentPersistenceAdapter(UbicacionMatriculaJpaRepository ubicaciones) {
        this.ubicaciones = ubicaciones;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Student> findBySectionId(Long sectionId) {
        return ubicaciones.findVigentesBySeccionId(sectionId).stream()
                .map(ubicacion -> toDomain(ubicacion.getMatricula().getEstudiante()))
                .toList();
    }

    private static Student toDomain(EstudianteEntity estudiante) {
        return new Student(
                estudiante.getId(),
                estudiante.getPersona().getNombreCompleto(),
                estudiante.getCodigoEstudiante());
    }
}
