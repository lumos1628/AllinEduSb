package com.allinedu.identity.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla personas (solo las columnas que usa el login). */
@Entity
@Table(name = "personas")
public class PersonaEntity {

    @Id
    private Long id;

    @Column(nullable = false)
    private String nombres;

    @Column(nullable = false)
    private String apellidos;

    protected PersonaEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getNombreCompleto() {
        return nombres + " " + apellidos;
    }
}
