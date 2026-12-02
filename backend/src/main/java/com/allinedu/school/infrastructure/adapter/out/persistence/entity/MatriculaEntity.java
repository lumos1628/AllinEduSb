package com.allinedu.school.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "matriculas")
public class MatriculaEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id")
    private EstudianteEntity estudiante;

    protected MatriculaEntity() {
    }

    public Long getId() {
        return id;
    }

    public EstudianteEntity getEstudiante() {
        return estudiante;
    }
}
