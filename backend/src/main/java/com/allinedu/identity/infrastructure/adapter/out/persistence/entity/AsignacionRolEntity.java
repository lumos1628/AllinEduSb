package com.allinedu.identity.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** Tabla asignaciones_roles: qué rol tiene una cuenta, con qué alcance y desde/hasta cuándo. */
@Entity
@Table(name = "asignaciones_roles")
public class AsignacionRolEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_usuario_id")
    private CuentaUsuarioEntity cuenta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rol_id")
    private RolEntity rol;

    @Column(name = "nivel_educativo_id")
    private Short nivelEducativoId;

    @Column(name = "reporta_a_cuenta_usuario_id")
    private Long reportaACuentaUsuarioId;

    @Column(name = "vigente_desde", nullable = false)
    private LocalDate vigenteDesde;

    @Column(name = "vigente_hasta")
    private LocalDate vigenteHasta;

    protected AsignacionRolEntity() {
    }

    public RolEntity getRol() {
        return rol;
    }

    public Short getNivelEducativoId() {
        return nivelEducativoId;
    }

    public Long getReportaACuentaUsuarioId() {
        return reportaACuentaUsuarioId;
    }

    public LocalDate getVigenteHasta() {
        return vigenteHasta;
    }
}
