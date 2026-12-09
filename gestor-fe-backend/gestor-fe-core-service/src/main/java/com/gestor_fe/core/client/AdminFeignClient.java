package com.gestor_fe.core.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.gestor_fe.core.dto.ConfiguracionFaseExtensionDto;
import com.gestor_fe.core.dto.ConfiguracionSistemaDto;
import com.gestor_fe.core.dto.CuentaCorreoInternaDto;
import com.gestor_fe.core.dto.EstadoSincronizacionDto;
import com.gestor_fe.core.dto.ExtensionDto;
import com.gestor_fe.core.dto.TipoDto;

@FeignClient(name = "admin-service", url = "${admin-service.url}")
public interface AdminFeignClient {

    @GetMapping("/api/v1/admin/tipo/buscar/{desc}")
    List<TipoDto> buscarPorDescripcion(@PathVariable("desc") String desc);

    @GetMapping("/api/v1/admin/tipo")
    List<TipoDto> listarTipos();

    @GetMapping("/api/v1/admin/extension")
    List<ExtensionDto> listarExtensiones();

    // 🚀 Nuevos métodos para consumir la parametrización dinámica
    @GetMapping("/api/v1/admin/configuracion-fase/fase/{faseId}")
    List<ConfiguracionFaseExtensionDto> obtenerConfiguracionesPorFase(@PathVariable("faseId") Long faseId);
    
    @GetMapping("/api/v1/admin/configuracion-sistema/codigo/{codigo}")
    ConfiguracionSistemaDto obtenerConfiguracionPorCodigo(@PathVariable("codigo") String codigo);

    @GetMapping("/api/v1/admin/cuenta-correo/internas")
    List<CuentaCorreoInternaDto> listarCuentasCorreoActivas();

    @GetMapping("/api/v1/admin/cuenta-correo/internas/{id}")
    CuentaCorreoInternaDto obtenerCuentaCorreoInterna(@PathVariable("id") Long id);

    @PutMapping("/api/v1/admin/cuenta-correo/{id}/estado-sincronizacion")
    void actualizarEstadoSincronizacion(@PathVariable("id") Long id, @RequestBody EstadoSincronizacionDto dto);
}