package com.gestor_fe.core.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
    name = "correo_procesado",
    schema = "gestor",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_correo_cuenta_msgid", columnNames = { "cuenta_correo_id", "message_id" })
    }
)
public class CorreoProcesado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cuenta_correo_id", nullable = false)
    private Long cuentaCorreoId;

    @Column(name = "nit", length = 20)
    private String nit;

    @Column(name = "message_id", nullable = false, length = 500)
    private String messageId;

    @Column(name = "uid_imap")
    private Long uidImap;

    @Column(name = "remitente", length = 250)
    private String remitente;

    @Column(name = "asunto", length = 500)
    private String asunto;

    @Column(name = "fecha_correo")
    private LocalDateTime fechaCorreo;

    @Column(name = "fecha_proceso", nullable = false)
    private LocalDateTime fechaProceso;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado; // PROCESADO, ERROR, OMITIDO

    @Column(name = "cantidad_adjuntos")
    private Integer cantidadAdjuntos;

    @Column(name = "cargue_id")
    private Long cargueId;

    @Column(name = "respuesta_enviada")
    private Boolean respuestaEnviada = false;

    @Column(name = "detalle", length = 2000)
    private String detalle;

}
