package com.allinedu.attendance.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "registros_asistencia")
@EntityListeners(AuditingEntityListener.class)
public class RegistroAsistenciaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jornada_id", nullable = false)
    private Long jornadaId;

    @Column(name = "ubicacion_matricula_id", nullable = false)
    private Long ubicacionMatriculaId;

    @Column(nullable = false)
    private String estado;

    @CreatedDate
    @Column(name = "registrado_at", nullable = false, updatable = false)
    private Instant registradoAt;

    protected RegistroAsistenciaEntity() {
    }

    public RegistroAsistenciaEntity(Long jornadaId, Long ubicacionMatriculaId, String estado) {
        this.jornadaId = jornadaId;
        this.ubicacionMatriculaId = ubicacionMatriculaId;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public Long getJornadaId() {
        return jornadaId;
    }

    public Long getUbicacionMatriculaId() {
        return ubicacionMatriculaId;
    }

    public String getEstado() {
        return estado;
    }
}
