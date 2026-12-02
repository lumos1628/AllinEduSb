package com.allinedu.identity.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Tabla cuentas_usuario. Las cuentas se crean con las semillas de Supabase; el backend solo las lee. */
@Entity
@Table(name = "cuentas_usuario")
public class CuentaUsuarioEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "persona_id")
    private PersonaEntity persona;

    @Column(nullable = false, unique = true)
    private String correo;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String estado;

    protected CuentaUsuarioEntity() {
    }

    public Long getId() {
        return id;
    }

    public PersonaEntity getPersona() {
        return persona;
    }

    public String getCorreo() {
        return correo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEstado() {
        return estado;
    }
}
