package com.gestor_fe.core.controller;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.gestor_fe.core.client.AdminFeignClient;
import com.gestor_fe.core.dto.ConfiguracionSistemaDto;
import com.gestor_fe.core.entity.CarguePago;
import com.gestor_fe.core.service.CarguePagoService;
import com.gestor_fe.core.service.SseNotificationService;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/v1/cargue-pago")
@CrossOrigin(origins = "*")
public class CarguePagoController {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarguePagoController.class);
    private static final String CODIGO_TAMANO_MAX_ZIP = "01";

    private final CarguePagoService carguePagoService;
    private final SseNotificationService sseNotificationService;
    private final AdminFeignClient adminFeignClient;

    @Value("${ruta.storage}")
    private String rutaStorage;

    public CarguePagoController(
            CarguePagoService carguePagoService,
            SseNotificationService sseNotificationService,
            AdminFeignClient adminFeignClient) {
        this.carguePagoService = carguePagoService;
        this.sseNotificationService = sseNotificationService;
        this.adminFeignClient = adminFeignClient;
    }

    @PostMapping("/procesar-zip")
    public ResponseEntity<?> procesarZipPagos(
            @RequestParam("file") MultipartFile multipartFile,
            @RequestParam("usuario") String usuario) {

        if (multipartFile == null || multipartFile.isEmpty()) {
            return ResponseEntity.badRequest().body("Debe adjuntar un archivo .zip válido.");
        }

        String extensionArchivo = StringUtils.getFilenameExtension(multipartFile.getOriginalFilename());
        if (extensionArchivo == null || !"zip".equalsIgnoreCase(extensionArchivo)) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                    .body("Formato inválido. Únicamente se permiten archivos con extensión .zip.");
        }

        long maxMb = 100;
        try {
            ConfiguracionSistemaDto configTamano = adminFeignClient.obtenerConfiguracionPorCodigo(CODIGO_TAMANO_MAX_ZIP);
            if (configTamano != null && configTamano.getValor() != null) {
                maxMb = Long.parseLong(configTamano.getValor().trim());
            }
        } catch (Exception e) {
            LOGGER.warn("⚠️ No se pudo obtener configuración [{}] vía Feign. Usando {} MB por defecto.", CODIGO_TAMANO_MAX_ZIP, maxMb);
        }

        long maxBytesPermitidos = maxMb * 1024L * 1024L;
        if (multipartFile.getSize() > maxBytesPermitidos) {
            double pesoMb = (double) multipartFile.getSize() / (1024L * 1024L);
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(String.format("El archivo pesa %.2f MB y supera el límite permitido de %d MB.", pesoMb, maxMb));
        }

        try {
            String originalFileName = multipartFile.getOriginalFilename() != null
                    ? multipartFile.getOriginalFilename()
                    : "soportes_tb_cp.zip";

            File carpetaDestino = new File(rutaStorage);
            if (!carpetaDestino.exists()) {
                carpetaDestino.mkdirs();
            }

            File zipTemp = new File(carpetaDestino, UUID.randomUUID() + "_TBCP_" + originalFileName);
            multipartFile.transferTo(zipTemp);

            CarguePago carguePago = new CarguePago();
            carguePago.setNombreArchivo(originalFileName);
            carguePago.setEstado("PROCESANDO");
            carguePago.setTotalArchivos(0);
            carguePago.setSoportesCargados(0);
            carguePago.setCantidadErrores(0);
            carguePago.setUsuario(usuario);
            carguePago.setCreatedAt(LocalDateTime.now());

            CarguePago saved = carguePagoService.save(carguePago);
            carguePagoService.runBatchJobAsynchronously(zipTemp, saved);

            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al guardar el archivo ZIP en el servidor: " + e.getMessage());
        }
    }

    @GetMapping("/paginable/activos")
    public ResponseEntity<?> listarPaginado(
            @RequestParam(value = "usuario", required = false, defaultValue = "") String usuario,
            @RequestParam(value = "roles", required = false) List<String> roles,
            Pageable pageable) {

        Pageable sorted = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));

        return ResponseEntity.ok(carguePagoService.findCarguesSegunRol(usuario, roles, sorted));
    }

    @GetMapping("/buscar/{texto}")
    public ResponseEntity<?> buscar(@PathVariable("texto") String texto) {
        return ResponseEntity.ok(carguePagoService.buscarActivosPorTexto(texto));
    }

    @GetMapping("/{id}/detalle")
    public ResponseEntity<?> detalle(@PathVariable("id") Long id) {
        return ResponseEntity.ok(carguePagoService.obtenerDetalle(id));
    }

    @GetMapping("/{id}/excel")
    public ResponseEntity<byte[]> descargarExcelResumen(@PathVariable("id") Long id) {
        try {
            byte[] bytes = carguePagoService.generarExcelResumen(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=resumen_cargue_tb_cp_" + id + ".xlsx");
            return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping(value = "/sse/subscribir/{usuario}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> subscribirNotificaciones(
            @PathVariable("usuario") String usuario,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Connection", "keep-alive");
        return ResponseEntity.ok(sseNotificationService.crearConexionPago(usuario));
    }

    @PutMapping("/deleted-at/{id}")
    public ResponseEntity<?> eliminarLogico(@PathVariable("id") Long id) {
        try {
            return ResponseEntity.ok(carguePagoService.eliminarLogico(id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al eliminar lógicamente el cargue TB/CP: " + e.getMessage());
        }
    }
}
