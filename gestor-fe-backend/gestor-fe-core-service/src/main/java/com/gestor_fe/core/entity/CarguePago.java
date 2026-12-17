package com.gestor_fe.core.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Entity
@Table(name = "cargue_pago", schema = "gestor")
public class CarguePago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_archivo", nullable = false, length = 300)
    private String nombreArchivo;

    /**
     * PROCESANDO, EXITO, PARCIAL, ERROR
     */
    @Column(name = "estado", nullable = false, length = 30)
    private String estado = "PROCESANDO";

    @Column(name = "total_archivos")
    private Integer totalArchivos = 0;

    @Column(name = "soportes_cargados")
    private Integer soportesCargados = 0;

    @Column(name = "cantidad_errores")
    private Integer cantidadErrores = 0;

    @Column(name = "usuario", length = 150)
    private String usuario;

    @Column(name = "job_execution_id")
    private Long jobExecutionId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "deleted_at")
    private LocalDate deletedAt;
}
