package com.allinedu.identity.infrastructure.adapter.out.persistence.repository;

import com.allinedu.identity.infrastructure.adapter.out.persistence.entity.CuentaUsuarioEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaUsuarioJpaRepository extends JpaRepository<CuentaUsuarioEntity, Long> {

    /** Consulta derivada del nombre; @EntityGraph trae la persona en el mismo SELECT. */
    @EntityGraph(attributePaths = "persona")
    Optional<CuentaUsuarioEntity> findByCorreo(String correo);
}
