package com.gestor_fe.admin.service.services;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.gestor_fe.admin.service.dto.CuentaCorreoInternaDto;
import com.gestor_fe.admin.service.dto.EstadoSincronizacionDto;
import com.gestor_fe.admin.service.model.entity.CuentaCorreo;
import com.service.common.service.GlobalService;

public interface CuentaCorreoService extends GlobalService<CuentaCorreo> {

	Page<CuentaCorreo> findByDeletedAtIsNull(Pageable pageable);

	List<CuentaCorreo> findByDescripcion(String desc);

	Map<String, Object> probarConexion(Long id);

	List<CuentaCorreoInternaDto> listarActivasInternas();

	CuentaCorreoInternaDto obtenerInternaPorId(Long id);

	void actualizarEstadoSincronizacion(Long id, EstadoSincronizacionDto dto);

}
