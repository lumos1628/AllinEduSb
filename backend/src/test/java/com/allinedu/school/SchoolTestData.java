package com.allinedu.school;

import com.allinedu.identity.IdentityTestData;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

public final class SchoolTestData {

    public static final String CLAVE = "clave-segura";

    private final JdbcTemplate jdbc;
    private final IdentityTestData identidades;
    private final long institucionId;
    private final long anioEscolarId;

    public SchoolTestData(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.identidades = new IdentityTestData(jdbc);
        this.institucionId = jdbc.queryForObject("""
                insert into instituciones_educativas (nombre, tipo_gestion)
                values ('IE de prueba', 'PUBLICA')
                returning id
                """, Long.class);
        this.anioEscolarId = jdbc.queryForObject("""
                insert into anios_escolares (institucion_id, anio, fecha_inicio, fecha_fin, estado)
                values (?, 2026, date '2026-03-01', date '2026-12-20', 'ACTIVO')
                returning id
                """, Long.class, institucionId);
    }

    public long seccion(String nombre, String gradoCodigo) {
        Short gradoId = jdbc.queryForObject(
                "select id from grados_educativos where codigo = ?", Short.class, gradoCodigo);
        return jdbc.queryForObject("""
                insert into secciones (anio_escolar_id, institucion_id, grado_id, nombre)
                values (?, ?, ?, ?)
                returning id
                """, Long.class, anioEscolarId, institucionId, gradoId, nombre);
    }

    public long cuenta(String nombres, String apellidos, String correo) {
        return identidades.cuenta(nombres, apellidos, correo, CLAVE, "ACTIVA");
    }

    public void rol(long cuentaId, String codigoRol) {
        identidades.rol(cuentaId, codigoRol);
    }

    public void asignacion(long cuentaId, long seccionId) {
        jdbc.update("""
                insert into asignaciones_docentes (cuenta_usuario_id, seccion_id, es_tutor)
                values (?, ?, true)
                """, cuentaId, seccionId);
    }

    public void asignacionCerrada(long cuentaId, long seccionId) {
        jdbc.update("""
                insert into asignaciones_docentes
                    (cuenta_usuario_id, seccion_id, es_tutor, vigente_desde, vigente_hasta)
                values (?, ?, true, date '2025-03-01', date '2025-12-20')
                """, cuentaId, seccionId);
    }

    public long estudiante(String nombres, String apellidos, String codigo, long seccionId) {
        Long personaId = jdbc.queryForObject("""
                insert into personas (nombres, apellidos) values (?, ?) returning id
                """, Long.class, nombres, apellidos);
        Long estudianteId = jdbc.queryForObject("""
                insert into estudiantes (persona_id, codigo_estudiante) values (?, ?) returning id
                """, Long.class, personaId, codigo);
        Long matriculaId = jdbc.queryForObject("""
                insert into matriculas (estudiante_id, anio_escolar_id, institucion_id)
                values (?, ?, ?) returning id
                """, Long.class, estudianteId, anioEscolarId, institucionId);
        jdbc.update("""
                insert into ubicaciones_matricula (matricula_id, seccion_id, fecha_inicio)
                values (?, ?, ?)
                """, matriculaId, seccionId, LocalDate.of(2026, 3, 1));
        return estudianteId;
    }

    public void cerrarUbicacion(long estudianteId) {
        jdbc.update("""
                update ubicaciones_matricula
                set fecha_fin = date '2026-06-30'
                where fecha_fin is null
                  and matricula_id in (select id from matriculas where estudiante_id = ?)
                """, estudianteId);
    }
}
