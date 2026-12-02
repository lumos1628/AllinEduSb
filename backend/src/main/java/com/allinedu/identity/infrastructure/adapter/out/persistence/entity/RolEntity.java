package com.allinedu.identity.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla roles (catálogo: DOCENTE, DIRECTOR, SUBDIRECTOR, SECRETARIA…). */
@Entity
@Table(name = "roles")
public class RolEntity {

    @Id
    private Short id;

    @Column(nullable = false, unique = true)
    private String codigo;

    protected RolEntity() {
    }

    public Short getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }
}
