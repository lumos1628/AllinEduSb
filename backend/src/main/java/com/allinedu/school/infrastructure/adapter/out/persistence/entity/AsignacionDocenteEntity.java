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
@Table(name = "asignaciones_docentes")
public class AsignacionDocenteEntity {

    @Id
    private Long id;

    @Column(name = "cuenta_usuario_id", nullable = false)
    private Long cuentaUsuarioId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seccion_id")
    private SeccionEntity seccion;

    @Column(name = "vigente_hasta")
    private LocalDate vigenteHasta;

    protected AsignacionDocenteEntity() {
    }

    public Long getId() {
        return id;
    }

    public Long getCuentaUsuarioId() {
        return cuentaUsuarioId;
    }

    public SeccionEntity getSeccion() {
        return seccion;
    }

    public LocalDate getVigenteHasta() {
        return vigenteHasta;
    }
}
