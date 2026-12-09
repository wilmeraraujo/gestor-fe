package com.gestor_fe.core.controller;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gestor_fe.core.dto.SincronizarCorreoRequestDto;
import com.gestor_fe.core.entity.CorreoProcesado;
import com.gestor_fe.core.service.CorreoIngestaService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/v1/cargue/correo")
public class CorreoIngestaController {

    private final CorreoIngestaService correoIngestaService;

    public CorreoIngestaController(CorreoIngestaService correoIngestaService) {
        this.correoIngestaService = correoIngestaService;
    }

    @PostMapping("/{cuentaId}/sincronizar")
    public ResponseEntity<Map<String, Object>> sincronizarCuenta(
            @PathVariable("cuentaId") Long cuentaId,
            @RequestBody(required = false) SincronizarCorreoRequestDto request) {

        SincronizarCorreoRequestDto req = request != null ? request : new SincronizarCorreoRequestDto();
        Map<String, Object> resultado = correoIngestaService.sincronizarCuentaManual(
                cuentaId,
                req.getFechaDesde(),
                req.getFechaHasta(),
                Boolean.TRUE.equals(req.getForzarReproceso()));

        boolean ok = Boolean.TRUE.equals(resultado.get("ok"));
        return ok ? ResponseEntity.ok(resultado) : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(resultado);
    }

    @GetMapping("/{cuentaId}/historial")
    public ResponseEntity<List<CorreoProcesado>> listarHistorial(@PathVariable("cuentaId") Long cuentaId) {
        return ResponseEntity.ok(correoIngestaService.listarHistorialCuenta(cuentaId));
    }

    @GetMapping("/{cuentaId}/historial/paginable")
    public ResponseEntity<Page<CorreoProcesado>> listarHistorialPaginado(
            @PathVariable("cuentaId") Long cuentaId,
            @RequestParam Map<String, String> params,
            Pageable pageable) {

        Pageable sorted = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "fechaProceso", "id"));

        return ResponseEntity.ok(correoIngestaService.listarHistorialPaginado(cuentaId, params, sorted));
    }

}
