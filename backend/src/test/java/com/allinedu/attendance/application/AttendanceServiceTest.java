package com.allinedu.attendance.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.attendance.domain.model.Attendance;
import com.allinedu.attendance.domain.model.AttendanceMark;
import com.allinedu.attendance.domain.model.EnrolledStudent;
import com.allinedu.attendance.domain.model.EstadoAsistencia;
import com.allinedu.attendance.domain.model.EstadoJornada;
import com.allinedu.attendance.domain.model.Jornada;
import com.allinedu.attendance.domain.port.out.AttendanceRepositoryPort;
import com.allinedu.attendance.domain.port.out.SectionRosterPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class AttendanceServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 1L;
    private static final LocalDate FECHA = LocalDate.of(2026, 9, 14);
    private static final Instant AHORA = Instant.parse("2026-09-14T15:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneId.of("America/Lima"));
    private static final EnrolledStudent ANA = new EnrolledStudent(1L, "Ana Torres");
    private static final EnrolledStudent BETO = new EnrolledStudent(2L, "Beto Quispe");

    private final AtomicReference<Jornada> guardada = new AtomicReference<>();
    private final AtomicReference<Long> registradaPor = new AtomicReference<>();
    private final AtomicReference<Instant> confirmadaAt = new AtomicReference<>();

    @Test
    void tomar_asistencia_crea_una_jornada_confirmada() {
        AttendanceService service = service(List.of(ANA, BETO), Optional.empty());

        List<Attendance> resultado = service.takeAttendance(DOCENTE, SECCION, FECHA,
                List.of(new AttendanceMark(1L, EstadoAsistencia.PRESENTE)));

        assertThat(guardada.get().estado()).isEqualTo(EstadoJornada.CONFIRMADA);
        assertThat(guardada.get().sectionId()).isEqualTo(SECCION);
        assertThat(guardada.get().date()).isEqualTo(FECHA);
        assertThat(guardada.get().registros()).extracting(Attendance::studentId).containsExactly(1L);
        assertThat(registradaPor.get()).isEqualTo(DOCENTE);
        assertThat(confirmadaAt.get()).isEqualTo(AHORA);
        assertThat(resultado).extracting(Attendance::studentName).containsExactly("Ana Torres");
        assertThat(resultado.get(0).present()).isTrue();
    }

    @Test
    void tomar_asistencia_con_tardanza_guarda_el_estado_y_cuenta_como_presente() {
        AttendanceService service = service(List.of(ANA), Optional.empty());

        List<Attendance> resultado = service.takeAttendance(DOCENTE, SECCION, FECHA,
                List.of(new AttendanceMark(1L, EstadoAsistencia.TARDANZA)));

        assertThat(guardada.get().registros().get(0).status()).isEqualTo(EstadoAsistencia.TARDANZA);
        assertThat(resultado.get(0).status()).isEqualTo(EstadoAsistencia.TARDANZA);
        assertThat(resultado.get(0).present()).isTrue();
    }

    @Test
    void tomar_asistencia_de_alumno_no_matriculado_lanza_404() {
        AttendanceService service = service(List.of(ANA), Optional.empty());

        assertThatThrownBy(() -> service.takeAttendance(DOCENTE, SECCION, FECHA,
                List.of(new AttendanceMark(99L, EstadoAsistencia.PRESENTE))))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("El alumno no está matriculado en esta sección");
        assertThat(guardada.get()).isNull();
    }

    @Test
    void tomar_asistencia_con_alumno_duplicado_usa_la_ultima_entrada() {
        AttendanceService service = service(List.of(ANA), Optional.empty());

        List<Attendance> resultado = service.takeAttendance(DOCENTE, SECCION, FECHA, List.of(
                new AttendanceMark(1L, EstadoAsistencia.PRESENTE),
                new AttendanceMark(1L, EstadoAsistencia.AUSENTE)));

        assertThat(guardada.get().registros()).hasSize(1);
        assertThat(guardada.get().registros().get(0).status()).isEqualTo(EstadoAsistencia.AUSENTE);
        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).present()).isFalse();
    }

    @Test
    void ver_asistencia_filtra_por_seccion_y_fecha() {
        Jornada existente = new Jornada(5L, SECCION, FECHA, EstadoJornada.CONFIRMADA,
                List.of(new Attendance(1L, "Ana Torres", FECHA, EstadoAsistencia.PRESENTE)));
        AttendanceService service = service(List.of(ANA), Optional.of(existente));

        List<Attendance> resultado = service.getAttendance(DOCENTE, SECCION, FECHA);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).studentName()).isEqualTo("Ana Torres");
        assertThat(resultado.get(0).present()).isTrue();
    }

    @Test
    void ver_asistencia_sin_registros_devuelve_lista_vacia() {
        AttendanceService service = service(List.of(ANA), Optional.empty());

        assertThat(service.getAttendance(DOCENTE, SECCION, FECHA)).isEmpty();
    }

    @Test
    void ver_asistencia_de_seccion_no_asignada_lanza_404() {
        AttendanceService service = new AttendanceService(
                repositorio(Optional.empty()),
                new SectionRosterPort() {
                    @Override
                    public void requireAssigned(Long teacherId, Long sectionId) {
                        throw new NotFoundException("Sección no encontrada o no asignada");
                    }

                    @Override
                    public List<EnrolledStudent> enrolledStudents(Long teacherId, Long sectionId) {
                        return List.of();
                    }
                },
                RELOJ);

        assertThatThrownBy(() -> service.getAttendance(DOCENTE, 99L, FECHA))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Sección no encontrada o no asignada");
    }

    private AttendanceService service(List<EnrolledStudent> matriculados, Optional<Jornada> existente) {
        SectionRosterPort roster = new SectionRosterPort() {
            @Override
            public void requireAssigned(Long teacherId, Long sectionId) {
            }

            @Override
            public List<EnrolledStudent> enrolledStudents(Long teacherId, Long sectionId) {
                return matriculados;
            }
        };
        return new AttendanceService(repositorio(existente), roster, RELOJ);
    }

    private AttendanceRepositoryPort repositorio(Optional<Jornada> existente) {
        return new AttendanceRepositoryPort() {
            @Override
            public Optional<Jornada> findBySectionAndDate(Long sectionId, LocalDate date) {
                return existente;
            }

            @Override
            public Jornada save(Jornada jornada, Long registeredBy, Instant confirmedAt) {
                guardada.set(jornada);
                registradaPor.set(registeredBy);
                AttendanceServiceTest.this.confirmadaAt.set(confirmedAt);
                return new Jornada(5L, jornada.sectionId(), jornada.date(), jornada.estado(),
                        jornada.registros());
            }
        };
    }
}
