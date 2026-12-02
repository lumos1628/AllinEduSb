package com.allinedu.school.infrastructure.adapter.out.persistence.repository;

import com.allinedu.school.infrastructure.adapter.out.persistence.entity.UbicacionMatriculaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UbicacionMatriculaJpaRepository extends JpaRepository<UbicacionMatriculaEntity, Long> {

    @EntityGraph(attributePaths = {"matricula", "matricula.estudiante", "matricula.estudiante.persona"})
    @Query("""
            select ubicacion
            from UbicacionMatriculaEntity ubicacion
            where ubicacion.seccion.id = :seccionId
              and ubicacion.fechaFin is null
            order by ubicacion.matricula.estudiante.persona.apellidos,
                     ubicacion.matricula.estudiante.persona.nombres
            """)
    List<UbicacionMatriculaEntity> findVigentesBySeccionId(@Param("seccionId") Long seccionId);
}
