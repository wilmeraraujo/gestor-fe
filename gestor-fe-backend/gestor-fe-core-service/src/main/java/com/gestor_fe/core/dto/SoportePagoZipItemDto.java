package com.gestor_fe.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SoportePagoZipItemDto {

    private String nombreArchivo;
    private String rutaInternaZip;
    private long tamano;
    private byte[] contenidoBytes;
    private String errorLectura;
}
