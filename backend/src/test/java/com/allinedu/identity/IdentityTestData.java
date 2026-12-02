package com.allinedu.identity;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Inserta personas, cuentas y roles en el PostgreSQL de Testcontainers (mismas tablas que Supabase). */
public final class IdentityTestData {

    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder(4);

    private final JdbcTemplate jdbc;

    public IdentityTestData(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Crea persona + cuenta con la clave cifrada en BCrypt y devuelve el id de la cuenta. */
    public long cuenta(String nombres, String apellidos, String correo, String clave, String estado) {
        Long personaId = jdbc.queryForObject(
                "insert into personas (nombres, apellidos) values (?, ?) returning id", Long.class, nombres, apellidos);
        return jdbc.queryForObject(
                "insert into cuentas_usuario (persona_id, correo, password_hash, estado) values (?, ?, ?, ?) returning id",
                Long.class, personaId, correo, BCRYPT.encode(clave), estado);
    }

    public void rol(long cuentaId, String codigoRol) {
        jdbc.update("""
                insert into asignaciones_roles (cuenta_usuario_id, rol_id)
                select ?, id from roles where codigo = ?""", cuentaId, codigoRol);
    }

    public void rolCerrado(long cuentaId, String codigoRol) {
        jdbc.update("""
                insert into asignaciones_roles (cuenta_usuario_id, rol_id, vigente_desde, vigente_hasta)
                select ?, id, date '2026-01-01', date '2026-02-01' from roles where codigo = ?""", cuentaId, codigoRol);
    }

    public void rolReportandoA(long cuentaId, String codigoRol, long supervisorId) {
        jdbc.update("""
                insert into asignaciones_roles (cuenta_usuario_id, rol_id, reporta_a_cuenta_usuario_id)
                select ?, id, ? from roles where codigo = ?""", cuentaId, supervisorId, codigoRol);
    }
}
