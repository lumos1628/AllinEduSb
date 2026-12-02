package com.allinedu.school.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "estudiantes")
public class EstudianteEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "persona_id")
    private EstudiantePersonaEntity persona;

    @Column(name = "codigo_estudiante", nullable = false)
    private String codigoEstudiante;

    protected EstudianteEntity() {
    }

    public Long getId() {
        return id;
    }

    public EstudiantePersonaEntity getPersona() {
        return persona;
    }

    public String getCodigoEstudiante() {
        return codigoEstudiante;
    }
}
