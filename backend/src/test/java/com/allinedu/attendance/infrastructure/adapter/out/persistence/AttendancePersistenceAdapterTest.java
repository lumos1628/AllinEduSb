package com.allinedu.attendance.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.TestcontainersConfig;
import com.allinedu.attendance.domain.model.Attendance;
import com.allinedu.attendance.domain.model.EstadoAsistencia;
import com.allinedu.attendance.domain.model.EstadoJornada;
import com.allinedu.attendance.domain.model.Jornada;
import com.allinedu.school.SchoolTestData;
import com.allinedu.shared.domain.exception.NotFoundException;
import com.allinedu.shared.infrastructure.config.AppConfig;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, AppConfig.class, AttendancePersistenceAdapterTest.CacheConfig.class,
        AttendancePersistenceAdapter.class})
class AttendancePersistenceAdapterTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 9, 14);
    private static final Instant AHORA = Instant.parse("2026-09-14T15:00:00Z");

    @Autowired
    AttendancePersistenceAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    SchoolTestData datos;
    long docente;
    long seccion;

    @BeforeEach
    void setUp() {
        datos = new SchoolTestData(jdbc);
        docente = datos.cuenta("Rosa", "Quispe", "persistencia.asistencia@test.allinedu");
        seccion = datos.seccion("A", "PRI-04");
    }

    @Test
    void crea_una_jornada_confirmada_con_confirmada_at_y_auditoria() {
        long ana = datos.estudiante("Ana", "Torres", "ASIS-001", seccion);
        long beto = datos.estudiante("Beto", "Quispe", "ASIS-002", seccion);

        Jornada guardada = adapter.save(new Jornada(null, seccion, FECHA, EstadoJornada.CONFIRMADA, List.of(
                new Attendance(ana, "Ana Torres", FECHA, EstadoAsistencia.PRESENTE),
                new Attendance(beto, "Beto Quispe", FECHA, EstadoAsistencia.TARDANZA))), docente, AHORA);

        assertThat(guardada.id()).isNotNull();
        assertThat(guardada.estado()).isEqualTo(EstadoJornada.CONFIRMADA);
        assertThat(guardada.registros()).extracting(Attendance::studentName)
                .containsExactly("Beto Quispe", "Ana Torres");

        assertThat(jdbc.queryForObject("""
                select count(*) from jornadas_asistencia
                where seccion_id = ? and fecha = ?
                  and estado = 'CONFIRMADA'
                  and registrada_por = ?
                  and confirmada_por = ?
                  and confirmada_at is not null
                  and created_at is not null
                """, Long.class, seccion, FECHA, docente, docente)).isEqualTo(1);

        assertThat(jdbc.queryForObject(
                "select confirmada_at from jornadas_asistencia where seccion_id = ? and fecha = ?",
                OffsetDateTime.class, seccion, FECHA).toInstant()).isEqualTo(AHORA);

        assertThat(jdbc.queryForObject("""
                select count(*) from registros_asistencia r
                join jornadas_asistencia j on j.id = r.jornada_id
                where j.seccion_id = ? and j.fecha = ?
                  and r.registrado_at is not null
                """, Long.class, seccion, FECHA)).isEqualTo(2);
    }

    @Test
    void volver_a_guardar_la_misma_fecha_reemplaza_los_registros() {
        long ana = datos.estudiante("Ana", "Torres", "ASIS-010", seccion);
        long beto = datos.estudiante("Beto", "Quispe", "ASIS-011", seccion);

        adapter.save(new Jornada(null, seccion, FECHA, EstadoJornada.CONFIRMADA, List.of(
                new Attendance(ana, "Ana Torres", FECHA, EstadoAsistencia.PRESENTE),
                new Attendance(beto, "Beto Quispe", FECHA, EstadoAsistencia.AUSENTE))), docente, AHORA);

        Jornada corregida = adapter.save(new Jornada(null, seccion, FECHA, EstadoJornada.CONFIRMADA,
                List.of(new Attendance(ana, "Ana Torres", FECHA, EstadoAsistencia.TARDANZA))),
                docente, AHORA.plusSeconds(60));

        assertThat(corregida.registros()).hasSize(1);
        assertThat(corregida.registros().get(0).status()).isEqualTo(EstadoAsistencia.TARDANZA);
        assertThat(jdbc.queryForObject("""
                select count(*) from jornadas_asistencia where seccion_id = ? and fecha = ?
                """, Long.class, seccion, FECHA)).isEqualTo(1);
        assertThat(jdbc.queryForObject("""
                select count(*) from registros_asistencia r
                join jornadas_asistencia j on j.id = r.jornada_id
                where j.seccion_id = ? and j.fecha = ?
                """, Long.class, seccion, FECHA)).isEqualTo(1);
    }

    @Test
    void lee_los_nombres_ordenados_por_apellidos_y_luego_nombres() {
        long anaZapata = datos.estudiante("Ana", "Zapata", "ASIS-020", seccion);
        long beto = datos.estudiante("Beto", "Quispe", "ASIS-021", seccion);
        long anaQuispe = datos.estudiante("Ana", "Quispe", "ASIS-022", seccion);

        Jornada guardada = adapter.save(new Jornada(null, seccion, FECHA, EstadoJornada.CONFIRMADA, List.of(
                new Attendance(anaZapata, "Ana Zapata", FECHA, EstadoAsistencia.PRESENTE),
                new Attendance(beto, "Beto Quispe", FECHA, EstadoAsistencia.PRESENTE),
                new Attendance(anaQuispe, "Ana Quispe", FECHA, EstadoAsistencia.PRESENTE))), docente, AHORA);

        assertThat(guardada.registros()).extracting(Attendance::studentName)
                .containsExactly("Ana Quispe", "Beto Quispe", "Ana Zapata");
        assertThat(guardada.registros()).extracting(Attendance::studentId)
                .containsExactly(anaQuispe, beto, anaZapata);
    }

    @Test
    void un_estudiante_sin_ubicacion_vigente_lanza_404() {
        long ana = datos.estudiante("Ana", "Torres", "ASIS-030", seccion);
        datos.cerrarUbicacion(ana);

        assertThatThrownBy(() -> adapter.save(
                new Jornada(null, seccion, FECHA, EstadoJornada.CONFIRMADA,
                        List.of(new Attendance(ana, "Ana Torres", FECHA, EstadoAsistencia.PRESENTE))),
                docente, AHORA))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("El alumno no está matriculado en esta sección");
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class CacheConfig {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }
    }
}
