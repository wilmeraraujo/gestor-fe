package com.gestor_fe.core.dto;

import java.time.LocalDate;

import lombok.Data;

@Data
public class SincronizarCorreoRequestDto {

    private LocalDate fechaDesde;
    private LocalDate fechaHasta;
    private Boolean forzarReproceso = false;

}
