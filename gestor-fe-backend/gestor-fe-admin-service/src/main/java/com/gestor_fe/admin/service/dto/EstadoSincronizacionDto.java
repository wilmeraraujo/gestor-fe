package com.gestor_fe.admin.service.dto;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class EstadoSincronizacionDto {

	private LocalDateTime ultimaEjecucion;
	private String ultimoEstado;
	private String ultimoMensaje;

}
