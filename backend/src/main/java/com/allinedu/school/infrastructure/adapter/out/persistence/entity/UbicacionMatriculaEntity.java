package com.allinedu.school.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "ubicaciones_matricula")
public class UbicacionMatriculaEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id")
    private MatriculaEntity matricula;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seccion_id")
    private SeccionEntity seccion;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    protected UbicacionMatriculaEntity() {
    }

    public Long getId() {
        return id;
    }

    public MatriculaEntity getMatricula() {
        return matricula;
    }

    public SeccionEntity getSeccion() {
        return seccion;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }
}
