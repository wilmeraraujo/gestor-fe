package com.gestor_fe.core.dto;

import com.gestor_fe.core.entity.DetalleCarguePago;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarguePagoResultadoDto {

    private DetalleCarguePago detalle;
    private Long facturaId;
    private String nitFactura;
    private String numeroFacturaReal;
    private Long faseIdFactura;
    private String estadoFactura;
    private String codigoExtension;
    private byte[] contenidoBytes;
}
