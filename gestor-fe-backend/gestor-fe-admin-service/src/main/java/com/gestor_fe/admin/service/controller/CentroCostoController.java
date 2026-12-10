package com.gestor_fe.admin.service.controller;

import java.time.LocalDateTime;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gestor_fe.admin.service.model.entity.CentroCosto;
import com.gestor_fe.admin.service.services.CentroCostoService;
import com.service.common.controller.GlobalController;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/v1/admin/centro-costo")
public class CentroCostoController extends GlobalController<CentroCosto, CentroCostoService> {

	private final CentroCostoService service;

	public CentroCostoController(CentroCostoService service) {
		this.service = service;
	}

	@GetMapping("/buscar/{desc}")
	public ResponseEntity<?> filter(@PathVariable String desc) {
		return ResponseEntity.ok(service.findByDescripcion(desc));
	}

	@GetMapping("/activos")
	public ResponseEntity<?> listActivos() {
		return ResponseEntity.ok(service.findAllActivos());
	}

	@GetMapping("/nit/{nit}")
	public ResponseEntity<?> listActivosByNit(@PathVariable String nit) {
		return ResponseEntity.ok(service.findActivosByNit(nit));
	}

	@GetMapping("/paginable/activos")
	public ResponseEntity<?> listAll(Pageable pageable) {

		Pageable sortedPageable = PageRequest.of(
				pageable.getPageNumber(),
				pageable.getPageSize(),
				Sort.by(Sort.Direction.DESC, "id"));

		return ResponseEntity.ok()
				.body(service.findByDeletedAtIsNull(sortedPageable));
	}

	@PutMapping("/deleted-at/{id}")
	public ResponseEntity<?> addDeletedAt(@PathVariable Long id) {
		Optional<CentroCosto> x = service.findById(id);

		if (x.isEmpty()) {
			return ResponseEntity.notFound().build();
		}

		CentroCosto xDb = x.get();
		xDb.setDeletedAt(LocalDateTime.now());
		return ResponseEntity.status(HttpStatus.CREATED).body(service.save(xDb));
	}

	@PutMapping("/{id}")
	public ResponseEntity<?> edit(@Validated @RequestBody CentroCosto x,
			BindingResult result,
			@PathVariable(name = "id") Long id,
			jakarta.servlet.http.HttpServletRequest request) {

		if (result.hasErrors()) {
			return this.validar(result);
		}

		Optional<CentroCosto> objeto = service.findById(id);
		if (objeto.isEmpty()) {
			return ResponseEntity.notFound().build();
		}

		CentroCosto xDb = objeto.get();
		String oldNit = xDb.getNit();
		String oldCodigo = xDb.getCodigo();
		String oldDescripcion = xDb.getDescripcion();

		xDb.setNit(x.getNit());
		xDb.setCodigo(x.getCodigo());
		xDb.setDescripcion(x.getDescripcion());
		xDb.setUpdatedAt(LocalDateTime.now());
		xDb.setDeletedAt(x.getDeletedAt());

		String observacion = "Anterior: [NIT: " + oldNit + " | Código: " + oldCodigo + " | Descripción: " + oldDescripcion
				+ "] -> Nuevo: [NIT: " + x.getNit() + " | Código: " + x.getCodigo() + " | Descripción: "
				+ x.getDescripcion() + "]";
		String username = this.extraerUsername(request, null);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(service.saveWithLog(xDb, "EDITAR", observacion, username));
	}

}
