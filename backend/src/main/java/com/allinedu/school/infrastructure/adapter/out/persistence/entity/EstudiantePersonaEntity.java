package com.allinedu.school.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "personas")
public class EstudiantePersonaEntity {

    @Id
    private Long id;

    @Column(nullable = false)
    private String nombres;

    @Column(nullable = false)
    private String apellidos;

    protected EstudiantePersonaEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getNombreCompleto() {
        return nombres + " " + apellidos;
    }
}
