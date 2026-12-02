package com.allinedu.identity.infrastructure.adapter.out.persistence.repository;

import com.allinedu.identity.infrastructure.adapter.out.persistence.entity.AsignacionRolEntity;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsignacionRolJpaRepository extends JpaRepository<AsignacionRolEntity, Long> {

    /** Las asignaciones abiertas (sin fecha de fin) de una cuenta, con su rol. */
    @EntityGraph(attributePaths = "rol")
    List<AsignacionRolEntity> findByCuentaIdAndVigenteHastaIsNull(Long cuentaId);
}
