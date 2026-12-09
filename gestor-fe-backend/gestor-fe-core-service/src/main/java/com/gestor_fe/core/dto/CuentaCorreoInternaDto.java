package com.gestor_fe.core.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class CuentaCorreoInternaDto {

    private Long id;
    private String codigo;
    private String descripcion;
    private String nit;
    private String correo;
    private String proveedor;
    private String hostImap;
    private Integer puertoImap;
    private Boolean usarSsl;
    private String hostSmtp;
    private Integer puertoSmtp;
    private String usuarioCorreo;
    private String passwordPlano;
    private String carpetaEntrada;
    private String carpetaProcesados;
    private String carpetaError;
    private String filtroAsunto;
    private String filtroRemitente;
    private Boolean soloNoLeidos;
    private Boolean responderErrores;
    private String codigoMovimiento;
    private LocalDate fechaInicioLectura;
    private Integer frecuenciaMinutos;
    private LocalDateTime ultimaEjecucion;

}
