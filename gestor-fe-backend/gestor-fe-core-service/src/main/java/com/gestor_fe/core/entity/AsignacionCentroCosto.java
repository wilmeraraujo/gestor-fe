package com.gestor_fe.core.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.ToString;

@Data
@Entity
@Table(name = "asignacion_centro_costo", schema = "gestor")
public class AsignacionCentroCosto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "factura_id", nullable = false)
    @JsonIgnoreProperties({"documentos", "gestiones", "items", "asignacionesCentroCosto", "cargue"})
    @ToString.Exclude
    private Factura factura;

    @Column(name = "centro_costo_id", nullable = false)
    private Long centroCostoId;

    @Column(name = "nit", length = 20)
    private String nit;

    @Column(name = "codigo_centro_costo", nullable = false, length = 50)
    private String codigoCentroCosto;

    @Column(name = "descripcion_centro_costo", length = 255)
    private String descripcionCentroCosto;

    @Column(name = "porcentaje", nullable = false, precision = 7, scale = 4)
    private BigDecimal porcentaje;

    @Column(name = "valor", nullable = false, precision = 18, scale = 2)
    private BigDecimal valor;

    @Column(name = "usuario", length = 100)
    private String usuario;

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
