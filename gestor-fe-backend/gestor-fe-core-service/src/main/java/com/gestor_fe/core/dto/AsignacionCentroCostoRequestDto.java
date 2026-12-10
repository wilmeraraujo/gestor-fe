package com.gestor_fe.core.dto;

import java.util.List;

import lombok.Data;

@Data
public class AsignacionCentroCostoRequestDto {
    private String usuario;
    private List<AsignacionCentroCostoItemDto> asignaciones;
}
