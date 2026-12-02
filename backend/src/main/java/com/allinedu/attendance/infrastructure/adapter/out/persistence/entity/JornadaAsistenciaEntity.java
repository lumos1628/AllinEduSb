package com.allinedu.attendance.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "jornadas_asistencia")
@EntityListeners(AuditingEntityListener.class)
public class JornadaAsistenciaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seccion_id", nullable = false)
    private Long seccionId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private String estado;

    @Column(name = "registrada_por", nullable = false)
    private Long registradaPor;

    @Column(name = "confirmada_por")
    private Long confirmadaPor;

    @Column(name = "confirmada_at")
    private Instant confirmadaAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected JornadaAsistenciaEntity() {
    }

    public JornadaAsistenciaEntity(Long seccionId, LocalDate fecha, String estado, Long registradaPor) {
        this.seccionId = seccionId;
        this.fecha = fecha;
        this.estado = estado;
        this.registradaPor = registradaPor;
    }

    public Long getId() {
        return id;
    }

    public Long getSeccionId() {
        return seccionId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setConfirmadaPor(Long confirmadaPor) {
        this.confirmadaPor = confirmadaPor;
    }

    public void setConfirmadaAt(Instant confirmadaAt) {
        this.confirmadaAt = confirmadaAt;
    }
}
