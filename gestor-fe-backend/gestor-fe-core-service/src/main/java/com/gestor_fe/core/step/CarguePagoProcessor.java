package com.gestor_fe.core.step;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;

import com.gestor_fe.core.client.AdminFeignClient;
import com.gestor_fe.core.dto.CarguePagoResultadoDto;
import com.gestor_fe.core.dto.ConfiguracionFaseExtensionDto;
import com.gestor_fe.core.dto.ExtensionDto;
import com.gestor_fe.core.dto.SoportePagoZipItemDto;
import com.gestor_fe.core.entity.DetalleCarguePago;
import com.gestor_fe.core.entity.Documento;
import com.gestor_fe.core.entity.Factura;
import com.gestor_fe.core.repository.DocumentoRepository;
import com.gestor_fe.core.repository.FacturaRepository;
import com.gestor_fe.core.util.SoportePagoFilenameValidator;
import com.gestor_fe.core.util.SoportePagoFilenameValidator.ParsedSoportePago;

public class CarguePagoProcessor implements ItemProcessor<SoportePagoZipItemDto, CarguePagoResultadoDto> {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarguePagoProcessor.class);
    private static final Long FASE_PAGO_ID = 4L;
    private static final Set<String> ESTADOS_BLOQUEADOS = Set.of(
            "ANULADO", "PAGADO", "RECHAZADO", "DEVOLUCIÓN", "DEVOLUCION",
            "FACTURA NO CONFORME", "DEVOLVER FACTURA ELECTRÓNICA"
    );

    private final Long carguePagoId;
    private final FacturaRepository facturaRepository;
    private final DocumentoRepository documentoRepository;
    private final AdminFeignClient adminFeignClient;

    private final Set<String> soportesAceptadosEnLote = ConcurrentHashMap.newKeySet();
    private final Map<String, String> extensionesPermitidasFase4 = new HashMap<>();
    private final Map<String, Integer> maxMbPorExtension = new HashMap<>();
    private boolean configFase4Cargada = false;

    public CarguePagoProcessor(
            Long carguePagoId,
            FacturaRepository facturaRepository,
            DocumentoRepository documentoRepository,
            AdminFeignClient adminFeignClient) {
        this.carguePagoId = carguePagoId;
        this.facturaRepository = facturaRepository;
        this.documentoRepository = documentoRepository;
        this.adminFeignClient = adminFeignClient;
    }

    @Override
    public CarguePagoResultadoDto process(SoportePagoZipItemDto item) {
        cargarConfiguracionFase4SiAplica();

        DetalleCarguePago detalle = new DetalleCarguePago();
        detalle.setCarguePagoId(carguePagoId);
        detalle.setNombreArchivo(item.getNombreArchivo() != null ? item.getNombreArchivo() : "desconocido");
        detalle.setCreatedAt(LocalDateTime.now());

        if (item.getErrorLectura() != null) {
            return errorResultado(detalle, item.getErrorLectura());
        }

        String nombreArchivo = item.getNombreArchivo();
        if (nombreArchivo == null || !nombreArchivo.contains(".")) {
            return errorResultado(detalle, "El archivo no tiene extensión válida. Se requiere extensión .pdf.");
        }

        int lastDot = nombreArchivo.lastIndexOf('.');
        String ext = nombreArchivo.substring(lastDot + 1).toLowerCase().trim();

        ParsedSoportePago parsed;
        try {
            parsed = SoportePagoFilenameValidator.parseAndValidate(nombreArchivo);
        } catch (IllegalArgumentException ex) {
            return errorResultado(detalle, ex.getMessage());
        }

        if (!extensionesPermitidasFase4.isEmpty() && !extensionesPermitidasFase4.containsKey(ext)) {
            return errorResultado(detalle, "La extensión .PDF no está habilitada en la configuración de Etapa 4 (Pendiente de pago).");
        }

        byte[] bytes = item.getContenidoBytes();
        if (bytes == null || bytes.length == 0) {
            return errorResultado(detalle, "El archivo PDF se encuentra vacío (0 bytes).");
        }

        int maxMb = maxMbPorExtension.getOrDefault(ext, 10);
        long maxBytes = (long) maxMb * 1024 * 1024;
        if (bytes.length > maxBytes) {
            double realMb = (double) bytes.length / (1024 * 1024);
            return errorResultado(detalle, String.format(
                    "El archivo pesa %.2f MB y supera el límite configurado para Etapa 4 (%d MB).",
                    realMb, maxMb));
        }

        String nit = parsed.getNit();
        String tipo = parsed.getTipo();
        String identificador = parsed.getIdentificador();
        String numeroFactura = parsed.getNumeroFactura();

        detalle.setNit(nit);
        detalle.setNumeroFactura(numeroFactura);
        detalle.setTipoSoporte(tipo);
        detalle.setIdentificador(identificador);

        // Buscar factura en BD por NIT + Número de Factura
        List<Factura> facturas = facturaRepository.findByNitAndNumeroFacturaIgnoreCaseAndDeletedAtIsNull(nit, numeroFactura);
        if (facturas == null || facturas.isEmpty()) {
            return errorResultado(detalle,
                    "No existe una factura activa en base de datos para NIT [" + nit + "] y No. Factura [" + numeroFactura + "].");
        }

        Factura facturaElegible = null;
        String motivoNoElegible = null;

        for (Factura f : facturas) {
            String estadoUpper = f.getEstado() != null ? f.getEstado().trim().toUpperCase() : "";
            Long faseId = f.getFaseId();

            if ("ANULADO".equals(estadoUpper)) {
                motivoNoElegible = "La factura [" + f.getNumeroFactura() + "] se encuentra en estado ANULADO.";
                continue;
            }
            if ("PAGADO".equals(estadoUpper)) {
                motivoNoElegible = "La factura [" + f.getNumeroFactura() + "] ya se encuentra en estado PAGADO.";
                continue;
            }
            if (ESTADOS_BLOQUEADOS.contains(estadoUpper)) {
                motivoNoElegible = "La factura [" + f.getNumeroFactura() + "] tiene estado [" + f.getEstado() + "] y no permite carga de soportes.";
                continue;
            }
            if (faseId != null && faseId > FASE_PAGO_ID) {
                motivoNoElegible = "La factura [" + f.getNumeroFactura() + "] ya superó la etapa Pendiente de pago (Fase actual: " + faseId + ").";
                continue;
            }

            facturaElegible = f;
            break;
        }

        if (facturaElegible == null) {
            return errorResultado(detalle, motivoNoElegible != null ? motivoNoElegible : "La factura no es elegible para carga de soportes.");
        }

        detalle.setFacturaId(facturaElegible.getId());

        // Validar soportes activos en BD + aceptados previamente en el mismo ZIP
        List<Documento> docsActivos = documentoRepository.findByFacturaIdAndDeletedAtIsNull(facturaElegible.getId());
        boolean tieneTbBd = docsActivos != null && docsActivos.stream()
                .anyMatch(d -> d.getRuta() != null && d.getRuta().contains("_TB_"));
        boolean tieneCpBd = docsActivos != null && docsActivos.stream()
                .anyMatch(d -> d.getRuta() != null && d.getRuta().contains("_PAGO_"));

        String claveLote = facturaElegible.getId() + "_" + tipo;
        boolean yaEnLoteTb = soportesAceptadosEnLote.contains(facturaElegible.getId() + "_TB");
        boolean yaEnLoteCp = soportesAceptadosEnLote.contains(facturaElegible.getId() + "_CP");

        boolean tieneTb = tieneTbBd || yaEnLoteTb;
        boolean tieneCp = tieneCpBd || yaEnLoteCp;

        if (tieneTb && tieneCp) {
            return errorResultado(detalle,
                    "La factura [" + facturaElegible.getNumeroFactura() + "] ya cuenta con ambos soportes activos (TB y CP).");
        }

        if ("TB".equals(tipo) && tieneTb) {
            String origenDup = yaEnLoteTb
                    ? " en este mismo archivo ZIP."
                    : "; solo se permite cargar el soporte CP faltante.";
            return errorResultado(detalle,
                    "La factura [" + facturaElegible.getNumeroFactura() + "] ya cuenta con soporte TB activo" + origenDup);
        }

        if ("CP".equals(tipo) && tieneCp) {
            String origenDup = yaEnLoteCp
                    ? " en este mismo archivo ZIP."
                    : "; solo se permite cargar el soporte TB faltante.";
            return errorResultado(detalle,
                    "La factura [" + facturaElegible.getNumeroFactura() + "] ya cuenta con soporte CP activo" + origenDup);
        }

        soportesAceptadosEnLote.add(claveLote);

        detalle.setEstado("CARGADO");
        detalle.setMensaje("Soporte " + tipo + " cargado correctamente (Identificador: " + identificador + ") para la factura ["
                + facturaElegible.getNumeroFactura() + "].");

        String codigoExtension = extensionesPermitidasFase4.getOrDefault(ext, "02");

        return new CarguePagoResultadoDto(
                detalle,
                facturaElegible.getId(),
                facturaElegible.getNit(),
                facturaElegible.getNumeroFactura(),
                facturaElegible.getFaseId() != null ? facturaElegible.getFaseId() : FASE_PAGO_ID,
                facturaElegible.getEstado() != null ? facturaElegible.getEstado() : "PENDIENTE",
                codigoExtension,
                bytes
        );
    }

    private CarguePagoResultadoDto errorResultado(DetalleCarguePago detalle, String mensaje) {
        detalle.setEstado("ERROR");
        detalle.setMensaje(mensaje);
        return new CarguePagoResultadoDto(detalle, null, null, null, null, null, null, null);
    }

    private void cargarConfiguracionFase4SiAplica() {
        if (configFase4Cargada) {
            return;
        }
        configFase4Cargada = true;
        try {
            List<ConfiguracionFaseExtensionDto> configs = adminFeignClient.obtenerConfiguracionesPorFase(FASE_PAGO_ID);
            List<ExtensionDto> extensiones = adminFeignClient.listarExtensiones();
            if (configs != null && !configs.isEmpty() && extensiones != null) {
                Map<Long, String> idToExtNorm = new HashMap<>();
                Map<Long, String> idToCodigo = new HashMap<>();
                for (ExtensionDto e : extensiones) {
                    if (e.getId() != null) {
                        String raw = (e.getCodigo() != null && !e.getCodigo().isBlank()) ? e.getCodigo() : e.getDescripcion();
                        if (raw != null) {
                            idToExtNorm.put(e.getId(), raw.toLowerCase().replace(".", "").trim());
                            idToCodigo.put(e.getId(), raw.trim());
                        }
                    }
                }
                for (ConfiguracionFaseExtensionDto c : configs) {
                    String extNorm = idToExtNorm.get(c.getExtensionId());
                    if (extNorm != null) {
                        extensionesPermitidasFase4.put(extNorm, idToCodigo.getOrDefault(c.getExtensionId(), "02"));
                        int maxMb = (c.getTamanoMaximoMb() != null && c.getTamanoMaximoMb() > 0) ? c.getTamanoMaximoMb() : 10;
                        maxMbPorExtension.put(extNorm, maxMb);
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warn("⚠️ No se pudo consultar parametrización de Fase 4 vía Feign, se usará .PDF y 10 MB por defecto: {}", e.getMessage());
        }
    }
}
