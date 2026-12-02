package com.allinedu.school.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "grados_educativos")
public class GradoEntity {

    @Id
    private Short id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String codigo;

    protected GradoEntity() {
    }

    public Short getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCodigo() {
        return codigo;
    }
}
