package com.gestor_fe.admin.service.controller;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestor_fe.admin.service.dto.EstadoSincronizacionDto;
import com.gestor_fe.admin.service.model.entity.CuentaCorreo;
import com.gestor_fe.admin.service.services.CuentaCorreoService;
import com.service.common.controller.GlobalController;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/v1/admin/cuenta-correo")
public class CuentaCorreoController extends GlobalController<CuentaCorreo, CuentaCorreoService> {

	private final CuentaCorreoService service;

	public CuentaCorreoController(CuentaCorreoService service) {
		this.service = service;
	}

	@GetMapping("/buscar/{desc}")
	public ResponseEntity<?> filter(@PathVariable String desc) {
		return ResponseEntity.ok(service.findByDescripcion(desc));
	}

	@GetMapping("/paginable/activos")
	public ResponseEntity<?> listAll(Pageable pageable) {
		Pageable sortedPageable = PageRequest.of(
				pageable.getPageNumber(),
				pageable.getPageSize(),
				Sort.by(Sort.Direction.DESC, "id"));

		return ResponseEntity.ok().body(service.findByDeletedAtIsNull(sortedPageable));
	}

	@PutMapping("/deleted-at/{id}")
	public ResponseEntity<?> addDeletedAt(@PathVariable Long id) {
		Optional<CuentaCorreo> x = service.findById(id);

		if (x.isEmpty()) {
			return ResponseEntity.notFound().build();
		}

		CuentaCorreo xDb = x.get();
		xDb.setDeletedAt(LocalDateTime.now());
		return ResponseEntity.status(HttpStatus.CREATED).body(service.save(xDb));
	}

	@PutMapping("/{id}")
	public ResponseEntity<?> edit(@Validated @RequestBody CuentaCorreo x,
			BindingResult result,
			@PathVariable(name = "id") Long id,
			jakarta.servlet.http.HttpServletRequest request) {

		if (result.hasErrors()) {
			return this.validar(result);
		}

		Optional<CuentaCorreo> objeto = service.findById(id);
		if (objeto.isEmpty()) {
			return ResponseEntity.notFound().build();
		}

		CuentaCorreo xDb = objeto.get();
		String oldNit = xDb.getNit();
		String oldCorreo = xDb.getCorreo();
		String oldCodigo = xDb.getCodigo();
		String oldDescripcion = xDb.getDescripcion();

		xDb.setNit(x.getNit());
		xDb.setCodigo(x.getCodigo());
		xDb.setDescripcion(x.getDescripcion());
		xDb.setCorreo(x.getCorreo());
		xDb.setProveedor(x.getProveedor());
		xDb.setHostImap(x.getHostImap());
		xDb.setPuertoImap(x.getPuertoImap());
		xDb.setUsarSsl(x.getUsarSsl());
		xDb.setHostSmtp(x.getHostSmtp());
		xDb.setPuertoSmtp(x.getPuertoSmtp());
		xDb.setUsuarioCorreo(x.getUsuarioCorreo());
		xDb.setPassword(x.getPassword());
		xDb.setCarpetaEntrada(x.getCarpetaEntrada());
		xDb.setCarpetaProcesados(x.getCarpetaProcesados());
		xDb.setCarpetaError(x.getCarpetaError());
		xDb.setFiltroAsunto(x.getFiltroAsunto());
		xDb.setFiltroRemitente(x.getFiltroRemitente());
		xDb.setSoloNoLeidos(x.getSoloNoLeidos());
		xDb.setResponderErrores(x.getResponderErrores());
		xDb.setCodigoMovimiento(x.getCodigoMovimiento());
		xDb.setFechaInicioLectura(x.getFechaInicioLectura());
		xDb.setFrecuenciaMinutos(x.getFrecuenciaMinutos());
		xDb.setUpdatedAt(LocalDateTime.now());
		xDb.setDeletedAt(x.getDeletedAt());

		String observacion = "Anterior: [NIT: " + oldNit + " | Correo: " + oldCorreo + " | Código: " + oldCodigo
				+ " | Descripción: " + oldDescripcion + "] -> Nuevo: [NIT: " + x.getNit() + " | Correo: "
				+ x.getCorreo() + " | Código: " + x.getCodigo() + " | Descripción: " + x.getDescripcion() + "]";
		String username = this.extraerUsername(request, null);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(service.saveWithLog(xDb, "EDITAR", observacion, username));
	}

	@PostMapping("/{id}/probar-conexion")
	public ResponseEntity<?> probarConexion(@PathVariable Long id) {
		Map<String, Object> res = service.probarConexion(id);
		boolean ok = Boolean.TRUE.equals(res.get("ok"));
		return ok ? ResponseEntity.ok(res) : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(res);
	}

	@GetMapping("/internas")
	public ResponseEntity<?> listarActivasInternas() {
		return ResponseEntity.ok(service.listarActivasInternas());
	}

	@GetMapping("/internas/{id}")
	public ResponseEntity<?> obtenerInternaPorId(@PathVariable Long id) {
		return ResponseEntity.ok(service.obtenerInternaPorId(id));
	}

	@PutMapping("/{id}/estado-sincronizacion")
	public ResponseEntity<?> actualizarEstadoSincronizacion(@PathVariable Long id,
			@RequestBody EstadoSincronizacionDto dto) {
		service.actualizarEstadoSincronizacion(id, dto);
		return ResponseEntity.noContent().build();
	}

}
