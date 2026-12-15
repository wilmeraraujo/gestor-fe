package com.gestor_fe.core.controller;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.gestor_fe.core.dto.AsignacionCentroCostoRequestDto;
import com.gestor_fe.core.dto.FacturaFilterDto;
import com.gestor_fe.core.dto.GestionDto;
import com.gestor_fe.core.entity.AsignacionCentroCosto;
import com.gestor_fe.core.entity.Factura;
import com.gestor_fe.core.entity.FacturaItem;
import com.gestor_fe.core.repository.FacturaItemRepository;
import com.gestor_fe.core.service.FacturaService;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/v1/factura")
public class FacturaController {

    private final FacturaService service;
    private final FacturaItemRepository facturaItemRepository;

    public FacturaController(FacturaService service, FacturaItemRepository facturaItemRepository) {
        this.service = service;
        this.facturaItemRepository = facturaItemRepository;
    }

    // =========================================================================
    // 📋 CONSULTAS Y BANDEJAS DE LECTURA
    // =========================================================================

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable("id") Long id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/items")
    public ResponseEntity<List<FacturaItem>> listarItems(@PathVariable("id") Long id) {
        return ResponseEntity.ok(facturaItemRepository.findByFacturaIdAndDeletedAtIsNullOrderByNumeroLineaAsc(id));
    }

    @GetMapping("/prestador/{nit}")
    public ResponseEntity<?> findByNit(@PathVariable("nit") String nit, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(service.findByNitAndDeletedAtIsNull(nit, sorted));
    }

    @GetMapping("/fase/1")
    public ResponseEntity<?> listarFase1(Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(service.findByFaseIdAndDeletedAtIsNull(1L, sorted));
    }

    @GetMapping("/fase/{faseId}")
    public ResponseEntity<?> listarFaseActiva(@PathVariable("faseId") Long faseId, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(service.findByFaseActiva(faseId, sorted));
    }

    @GetMapping("/seguimiento")
    public ResponseEntity<?> listarSeguimiento(Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(service.findByDeletedAtIsNull(sorted));
    }

    // =========================================================================
    // 🔍 BÚSQUEDA DINÁMICA JPA CRITERIA Y TRAZABILIDAD
    // =========================================================================

    @PostMapping("/buscar-criteria")
    public ResponseEntity<?> buscarConCriteria(@RequestBody FacturaFilterDto filtro, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(service.buscarConCriteria(filtro, sorted));
    }

    @PostMapping("/trazabilidad/buscar")
    public ResponseEntity<?> buscarTrazabilidadSegunRol(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestBody(required = false) FacturaFilterDto filtro,
            Pageable pageable) {

        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return ResponseEntity.ok(service.buscarTrazabilidadSegunRol(nitPrestador, roles, filtro, sorted));
    }

    @PostMapping("/trazabilidad/exportar-excel")
    public ResponseEntity<byte[]> exportarTrazabilidadExcel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        byte[] excelBytes = service.exportarFacturasExcel(nitPrestador, roles, filtro);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=trazabilidad_facturas.xlsx")
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @PostMapping("/reportes/formato-1001-excel")
    public ResponseEntity<byte[]> exportarFormato1001Excel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestParam(value = "anioGravable", required = false) Integer anioGravable,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        if (filtro == null) {
            filtro = new FacturaFilterDto();
        }

        if (anioGravable != null && filtro.getFechaEmisionDesde() == null && filtro.getFechaEmisionHasta() == null) {
            filtro.setFechaEmisionDesde(java.time.LocalDate.of(anioGravable, 1, 1));
            filtro.setFechaEmisionHasta(java.time.LocalDate.of(anioGravable, 12, 31));
        }

        byte[] excelBytes = service.exportarFormato1001Excel(nitPrestador, roles, filtro);

        String filename = "formato_1001_dian_"
                + (anioGravable != null ? anioGravable : java.time.LocalDate.now().getYear()) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @PostMapping("/reportes/formato-1003-excel")
    public ResponseEntity<byte[]> exportarFormato1003Excel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestParam(value = "anioGravable", required = false) Integer anioGravable,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        if (filtro == null) {
            filtro = new FacturaFilterDto();
        }

        if (anioGravable != null && filtro.getFechaEmisionDesde() == null && filtro.getFechaEmisionHasta() == null) {
            filtro.setFechaEmisionDesde(java.time.LocalDate.of(anioGravable, 1, 1));
            filtro.setFechaEmisionHasta(java.time.LocalDate.of(anioGravable, 12, 31));
        }

        byte[] excelBytes = service.exportarFormato1003Excel(nitPrestador, roles, filtro);
        String filename = "formato_1003_dian_"
                + (anioGravable != null ? anioGravable : java.time.LocalDate.now().getYear()) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @PostMapping("/reportes/formato-1005-excel")
    public ResponseEntity<byte[]> exportarFormato1005Excel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestParam(value = "anioGravable", required = false) Integer anioGravable,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        if (filtro == null) {
            filtro = new FacturaFilterDto();
        }

        if (anioGravable != null && filtro.getFechaEmisionDesde() == null && filtro.getFechaEmisionHasta() == null) {
            filtro.setFechaEmisionDesde(java.time.LocalDate.of(anioGravable, 1, 1));
            filtro.setFechaEmisionHasta(java.time.LocalDate.of(anioGravable, 12, 31));
        }

        byte[] excelBytes = service.exportarFormato1005Excel(nitPrestador, roles, filtro);
        String filename = "formato_1005_iva_descontable_"
                + (anioGravable != null ? anioGravable : java.time.LocalDate.now().getYear()) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @PostMapping("/reportes/formato-1006-excel")
    public ResponseEntity<byte[]> exportarFormato1006Excel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestParam(value = "anioGravable", required = false) Integer anioGravable,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        if (filtro == null) {
            filtro = new FacturaFilterDto();
        }

        if (anioGravable != null && filtro.getFechaEmisionDesde() == null && filtro.getFechaEmisionHasta() == null) {
            filtro.setFechaEmisionDesde(java.time.LocalDate.of(anioGravable, 1, 1));
            filtro.setFechaEmisionHasta(java.time.LocalDate.of(anioGravable, 12, 31));
        }

        byte[] excelBytes = service.exportarFormato1006Excel(nitPrestador, roles, filtro);
        String filename = "formato_1006_iva_generado_"
                + (anioGravable != null ? anioGravable : java.time.LocalDate.now().getYear()) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @PostMapping("/reportes/formato-1007-excel")
    public ResponseEntity<byte[]> exportarFormato1007Excel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestParam(value = "anioGravable", required = false) Integer anioGravable,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        if (filtro == null) {
            filtro = new FacturaFilterDto();
        }

        if (anioGravable != null && filtro.getFechaEmisionDesde() == null && filtro.getFechaEmisionHasta() == null) {
            filtro.setFechaEmisionDesde(java.time.LocalDate.of(anioGravable, 1, 1));
            filtro.setFechaEmisionHasta(java.time.LocalDate.of(anioGravable, 12, 31));
        }

        byte[] excelBytes = service.exportarFormato1007Excel(nitPrestador, roles, filtro);
        String filename = "formato_1007_ingresos_"
                + (anioGravable != null ? anioGravable : java.time.LocalDate.now().getYear()) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @PostMapping("/reportes/formatos-exogena-consolidado-excel")
    public ResponseEntity<byte[]> exportarFormatosExogenaConsolidadoExcel(
            @RequestParam(value = "nitPrestador", required = false) String nitPrestador,
            @RequestParam(value = "roles", required = false) List<String> roles,
            @RequestParam(value = "anioGravable", required = false) Integer anioGravable,
            @RequestBody(required = false) FacturaFilterDto filtro) {

        if (filtro == null) {
            filtro = new FacturaFilterDto();
        }

        if (anioGravable != null && filtro.getFechaEmisionDesde() == null && filtro.getFechaEmisionHasta() == null) {
            filtro.setFechaEmisionDesde(java.time.LocalDate.of(anioGravable, 1, 1));
            filtro.setFechaEmisionHasta(java.time.LocalDate.of(anioGravable, 12, 31));
        }

        byte[] excelBytes = service.exportarFormatosExogenaConsolidadoExcel(nitPrestador, roles, filtro);
        String filename = "exogena_dian_consolidado_"
                + (anioGravable != null ? anioGravable : java.time.LocalDate.now().getYear()) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    // =========================================================================
    // ⚙️ ENDPOINTS DE TRANSICIÓN Y GESTIÓN DE ETAPAS (CON USUARIO)
    // =========================================================================

    // ⚙️ Transición Estándar por JSON (Fases 1, 3, 4 y rechazos)
    @PutMapping("/{id}/procesar-fase/{faseId}")
    public ResponseEntity<Factura> procesarTransicion(
            @PathVariable("id") Long id,
            @PathVariable("faseId") Long faseId,
            @RequestBody GestionDto dto) {

        return ResponseEntity.ok(service.procesarTransicionFase(id, faseId, dto));
    }

    // 🏦 FASE 2: Procesar causación con PDF adjunto + Usuario
    @PostMapping(value = "/{id}/causacion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Factura> procesarCausacionFase2(
            @PathVariable("id") Long id,
            @RequestParam(value = "codigoTipoRegistroContable", required = false) String codigoTipoRegistroContable,
            @RequestParam(value = "tipoRegistroContableId", required = false) String tipoRegistroContableIdFallback,
            @RequestParam("numeroCausacion") String numeroCausacion,
            @RequestParam(value = "usuario", required = false) String usuario, // 👈 Captura el usuario
            @RequestParam(value = "archivo", required = false) MultipartFile archivo) {

        String codigoFinal = (codigoTipoRegistroContable != null && !codigoTipoRegistroContable.isBlank())
                ? codigoTipoRegistroContable
                : tipoRegistroContableIdFallback;

        return ResponseEntity.ok(service.procesarCausacionFase2(id, codigoFinal, numeroCausacion, usuario, archivo));
    }

    // 💸 FASE 4: Registrar pago y soportes + Usuario
    @PostMapping(value = "/{id}/pago", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Factura> procesarPagoFase4(
            @PathVariable("id") Long id,
            @RequestParam(value = "codigoTipoRegistroContable", required = false) String codigoTipoRegistroContable,
            @RequestParam(value = "tipoRegistroContableId", required = false) String tipoRegistroContableIdFallback,
            @RequestParam(value = "numeroCausacion", required = false) String numeroCausacion,
            @RequestParam(value = "usuario", required = false) String usuario, // 👈 Captura el usuario
            @RequestParam(value = "soporteTb", required = false) MultipartFile soporteTb,
            @RequestParam(value = "comprobantePago", required = false) MultipartFile comprobantePago) {

        String codigoFinal = (codigoTipoRegistroContable != null && !codigoTipoRegistroContable.isBlank())
                ? codigoTipoRegistroContable
                : tipoRegistroContableIdFallback;

        return ResponseEntity
                .ok(service.procesarPagoFase4(id, codigoFinal, numeroCausacion, usuario, soporteTb, comprobantePago));
    }

    // 🏷️ ASIGNAR CONCEPTO CONTABLE A FACTURA
    @PutMapping("/{id}/concepto")
    public ResponseEntity<Factura> asignarConcepto(
            @PathVariable("id") Long id,
            @RequestParam(value = "codigoConcepto", required = false) String codigoConcepto,
            @RequestParam(value = "usuario", required = false) String usuario,
            @RequestBody(required = false) java.util.Map<String, String> body) {

        String conceptoFinal = codigoConcepto;
        if (conceptoFinal == null && body != null && body.containsKey("codigoConcepto")) {
            conceptoFinal = body.get("codigoConcepto");
        }
        String usuarioFinal = usuario;
        if (usuarioFinal == null && body != null && body.containsKey("usuario")) {
            usuarioFinal = body.get("usuario");
        }

        return ResponseEntity.ok(service.asignarConcepto(id, conceptoFinal, usuarioFinal));
    }

    // 🏢 ASIGNAR UNO O MÁS CENTROS DE COSTOS A FACTURA
    @GetMapping("/{id}/centros-costo")
    public ResponseEntity<List<AsignacionCentroCosto>> listarCentrosCosto(@PathVariable("id") Long id) {
        return ResponseEntity.ok(service.listarCentrosCostoPorFactura(id));
    }

    @PutMapping("/{id}/centros-costo")
    public ResponseEntity<Factura> asignarCentrosCosto(
            @PathVariable("id") Long id,
            @RequestBody AsignacionCentroCostoRequestDto request) {
        return ResponseEntity.ok(service.asignarCentrosCosto(id, request));
    }

    // 📌 ACTUALIZAR PILA Y AÑO-MES PILA EN LÍNEA
    @PutMapping("/{id}/pila")
    public ResponseEntity<Factura> actualizarPila(
            @PathVariable("id") Long id,
            @RequestBody java.util.Map<String, String> body) {

        boolean actualizarPila = body != null && body.containsKey("pila");
        boolean actualizarAnioMesPila = body != null && body.containsKey("anioMesPila");
        String pila = actualizarPila ? body.get("pila") : null;
        String anioMesPila = actualizarAnioMesPila ? body.get("anioMesPila") : null;
        String usuario = body != null ? body.get("usuario") : null;

        return ResponseEntity.ok(
                service.actualizarPila(id, actualizarPila, pila, actualizarAnioMesPila, anioMesPila, usuario)
        );
    }
}
