package com.allinedu.attendance.infrastructure.adapter.out.persistence;

import com.allinedu.attendance.domain.model.Attendance;
import com.allinedu.attendance.domain.model.EstadoAsistencia;
import com.allinedu.attendance.domain.model.EstadoJornada;
import com.allinedu.attendance.domain.model.Jornada;
import com.allinedu.attendance.domain.port.out.AttendanceRepositoryPort;
import com.allinedu.attendance.infrastructure.adapter.out.persistence.entity.JornadaAsistenciaEntity;
import com.allinedu.attendance.infrastructure.adapter.out.persistence.entity.RegistroAsistenciaEntity;
import com.allinedu.attendance.infrastructure.adapter.out.persistence.repository.EnrolledLocation;
import com.allinedu.attendance.infrastructure.adapter.out.persistence.repository.JornadaAsistenciaJpaRepository;
import com.allinedu.attendance.infrastructure.adapter.out.persistence.repository.RegistroAsistenciaJpaRepository;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AttendancePersistenceAdapter implements AttendanceRepositoryPort {

    private final JornadaAsistenciaJpaRepository jornadas;
    private final RegistroAsistenciaJpaRepository registros;

    AttendancePersistenceAdapter(JornadaAsistenciaJpaRepository jornadas,
                                 RegistroAsistenciaJpaRepository registros) {
        this.jornadas = jornadas;
        this.registros = registros;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Jornada> findBySectionAndDate(Long sectionId, LocalDate date) {
        return jornadas.findBySeccionIdAndFecha(sectionId, date).map(this::toDomain);
    }

    @Override
    @Transactional
    public Jornada save(Jornada jornada, Long registeredBy, Instant confirmedAt) {
        JornadaAsistenciaEntity entity = jornadas
                .findBySeccionIdAndFecha(jornada.sectionId(), jornada.date())
                .orElseGet(() -> new JornadaAsistenciaEntity(
                        jornada.sectionId(), jornada.date(), EstadoJornada.CONFIRMADA.name(), registeredBy));

        entity.setEstado(EstadoJornada.CONFIRMADA.name());
        entity.setConfirmadaPor(registeredBy);
        entity.setConfirmadaAt(confirmedAt);
        JornadaAsistenciaEntity saved = jornadas.saveAndFlush(entity);

        registros.deleteByJornadaId(saved.getId());

        Map<Long, Long> ubicacionesPorEstudiante = registros.findVigentesBySeccionId(jornada.sectionId()).stream()
                .collect(Collectors.toMap(EnrolledLocation::getStudentId, EnrolledLocation::getUbicacionId,
                        (existente, nuevo) -> existente));

        List<RegistroAsistenciaEntity> nuevos = jornada.registros().stream()
                .map(asistencia -> {
                    Long ubicacionId = ubicacionesPorEstudiante.get(asistencia.studentId());
                    if (ubicacionId == null) {
                        throw new NotFoundException("El alumno no está matriculado en esta sección");
                    }
                    return new RegistroAsistenciaEntity(saved.getId(), ubicacionId, asistencia.status().name());
                })
                .toList();
        registros.saveAllAndFlush(nuevos);

        return findBySectionAndDate(jornada.sectionId(), jornada.date())
                .orElseThrow(() -> new NotFoundException("No se pudo guardar la asistencia"));
    }

    private Jornada toDomain(JornadaAsistenciaEntity jornada) {
        List<Attendance> asistencias = registros.findRecordsByJornadaId(jornada.getId()).stream()
                .map(row -> new Attendance(
                        row.getStudentId(),
                        row.getStudentName(),
                        jornada.getFecha(),
                        EstadoAsistencia.fromPersisted(row.getStatus())))
                .toList();
        return new Jornada(
                jornada.getId(),
                jornada.getSeccionId(),
                jornada.getFecha(),
                EstadoJornada.fromPersisted(jornada.getEstado()),
                asistencias);
    }
}
