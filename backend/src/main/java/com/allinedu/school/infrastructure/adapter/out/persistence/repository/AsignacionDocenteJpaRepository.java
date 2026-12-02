package com.allinedu.school.infrastructure.adapter.out.persistence.repository;

import com.allinedu.school.infrastructure.adapter.out.persistence.entity.AsignacionDocenteEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsignacionDocenteJpaRepository extends JpaRepository<AsignacionDocenteEntity, Long> {

    @EntityGraph(attributePaths = {"seccion", "seccion.grado"})
    List<AsignacionDocenteEntity> findByCuentaUsuarioIdAndVigenteHastaIsNullOrderBySeccionIdAsc(
            Long cuentaUsuarioId);

    @EntityGraph(attributePaths = {"seccion", "seccion.grado"})
    Optional<AsignacionDocenteEntity> findFirstByCuentaUsuarioIdAndSeccionIdAndVigenteHastaIsNull(
            Long cuentaUsuarioId, Long seccionId);
}
