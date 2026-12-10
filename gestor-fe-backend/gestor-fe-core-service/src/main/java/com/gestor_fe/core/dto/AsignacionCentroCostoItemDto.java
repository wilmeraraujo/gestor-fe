package com.gestor_fe.core.dto;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class AsignacionCentroCostoItemDto {
    private Long centroCostoId;
    private String nit;
    private String codigoCentroCosto;
    private String descripcionCentroCosto;
    private BigDecimal porcentaje;
    private BigDecimal valor;
}
