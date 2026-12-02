package com.allinedu.attendance.infrastructure.adapter.out.persistence.repository;

import com.allinedu.attendance.infrastructure.adapter.out.persistence.entity.RegistroAsistenciaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistroAsistenciaJpaRepository extends JpaRepository<RegistroAsistenciaEntity, Long> {

    @Modifying
    @Query("delete from RegistroAsistenciaEntity registro where registro.jornadaId = :jornadaId")
    void deleteByJornadaId(@Param("jornadaId") Long jornadaId);

    @Query(value = """
            select e.id as "studentId",
                   p.nombres || ' ' || p.apellidos as "studentName",
                   r.estado as "status"
            from registros_asistencia r
            join ubicaciones_matricula u on u.id = r.ubicacion_matricula_id
            join matriculas m on m.id = u.matricula_id
            join estudiantes e on e.id = m.estudiante_id
            join personas p on p.id = e.persona_id
            where r.jornada_id = :jornadaId
            order by p.apellidos, p.nombres
            """, nativeQuery = true)
    List<AttendanceRecordRow> findRecordsByJornadaId(@Param("jornadaId") Long jornadaId);

    @Query(value = """
            select e.id as "studentId",
                   u.id as "ubicacionId"
            from ubicaciones_matricula u
            join matriculas m on m.id = u.matricula_id
            join estudiantes e on e.id = m.estudiante_id
            where u.seccion_id = :seccionId
              and u.fecha_fin is null
            """, nativeQuery = true)
    List<EnrolledLocation> findVigentesBySeccionId(@Param("seccionId") Long seccionId);
}
