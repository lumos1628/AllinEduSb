package com.allinedu.attendance.infrastructure.adapter.out.persistence.repository;

import com.allinedu.attendance.infrastructure.adapter.out.persistence.entity.JornadaAsistenciaEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JornadaAsistenciaJpaRepository extends JpaRepository<JornadaAsistenciaEntity, Long> {

    Optional<JornadaAsistenciaEntity> findBySeccionIdAndFecha(Long seccionId, LocalDate fecha);
}
