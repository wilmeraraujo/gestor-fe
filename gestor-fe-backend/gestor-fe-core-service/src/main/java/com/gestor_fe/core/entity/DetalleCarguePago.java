package com.gestor_fe.core.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Entity
@Table(name = "detalle_cargue_pago", schema = "gestor")
public class DetalleCarguePago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cargue_pago_id", nullable = false)
    private Long carguePagoId;

    @Column(name = "nombre_archivo", nullable = false, length = 300)
    private String nombreArchivo;

    @Column(name = "nit", length = 30)
    private String nit;

    @Column(name = "numero_factura", length = 60)
    private String numeroFactura;

    @Column(name = "tipo_soporte", length = 10)
    private String tipoSoporte;

    @Column(name = "identificador", length = 100)
    private String identificador;

    /**
     * CARGADO o ERROR
     */
    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    @Column(name = "mensaje", columnDefinition = "TEXT")
    private String mensaje;

    @Column(name = "factura_id")
    private Long facturaId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
