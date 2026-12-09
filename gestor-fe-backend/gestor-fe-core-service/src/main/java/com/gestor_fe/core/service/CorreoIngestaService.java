package com.gestor_fe.core.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Predicate;

import com.gestor_fe.core.client.AdminFeignClient;
import com.gestor_fe.core.dto.CuentaCorreoInternaDto;
import com.gestor_fe.core.dto.EstadoSincronizacionDto;
import com.gestor_fe.core.entity.Cargue;
import com.gestor_fe.core.entity.CorreoProcesado;
import com.gestor_fe.core.entity.ErrorCargue;
import com.gestor_fe.core.repository.CargueRepository;
import com.gestor_fe.core.repository.CorreoProcesadoRepository;
import com.gestor_fe.core.repository.ErrorCargueRepository;

import jakarta.mail.Address;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;
import jakarta.mail.UIDFolder;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeUtility;
import jakarta.mail.search.AndTerm;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.FlagTerm;
import jakarta.mail.search.ReceivedDateTerm;
import jakarta.mail.search.SearchTerm;

@Service
public class CorreoIngestaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CorreoIngestaService.class);

    private static final Set<String> EXTENSIONES_IMAGEN_FIRMA = Set.of(
            "png", "jpg", "jpeg", "gif", "bmp", "webp", "svg", "ico", "p7s", "asc");

    private final AdminFeignClient adminFeignClient;
    private final CargueService cargueService;
    private final CargueRepository cargueRepository;
    private final ErrorCargueRepository errorCargueRepository;
    private final CorreoProcesadoRepository correoProcesadoRepository;

    private final Map<Long, Boolean> cuentasEnEjecucion = new ConcurrentHashMap<>();

    @Value("${ruta.storage}")
    private String rutaStorage;

    public CorreoIngestaService(
            AdminFeignClient adminFeignClient,
            CargueService cargueService,
            CargueRepository cargueRepository,
            ErrorCargueRepository errorCargueRepository,
            CorreoProcesadoRepository correoProcesadoRepository) {
        this.adminFeignClient = adminFeignClient;
        this.cargueService = cargueService;
        this.cargueRepository = cargueRepository;
        this.errorCargueRepository = errorCargueRepository;
        this.correoProcesadoRepository = correoProcesadoRepository;
    }

    @Scheduled(fixedDelayString = "${mail.ingesta.poll-ms:60000}", initialDelay = 20000)
    public void ejecutarLecturaAutomatica() {
        List<CuentaCorreoInternaDto> cuentas;
        try {
            cuentas = adminFeignClient.listarCuentasCorreoActivas();
        } catch (Exception e) {
            LOGGER.warn("⚠️ No se pudieron consultar las cuentas de correo activas desde admin-service: {}",
                    e.getMessage());
            return;
        }

        if (cuentas == null || cuentas.isEmpty()) {
            return;
        }

        LocalDateTime ahora = LocalDateTime.now();
        for (CuentaCorreoInternaDto cuenta : cuentas) {
            int freq = (cuenta.getFrecuenciaMinutos() != null && cuenta.getFrecuenciaMinutos() > 0)
                    ? cuenta.getFrecuenciaMinutos()
                    : 5;

            boolean tocaEjecutar = cuenta.getUltimaEjecucion() == null
                    || !cuenta.getUltimaEjecucion().plusMinutes(freq).isAfter(ahora);

            if (tocaEjecutar) {
                try {
                    sincronizarCuentaInternal(cuenta, cuenta.getFechaInicioLectura(), null, false);
                } catch (Exception e) {
                    LOGGER.error("❌ Error en lectura automática para cuenta {}: {}", cuenta.getCorreo(), e.getMessage());
                }
            }
        }
    }

    public Map<String, Object> sincronizarCuentaManual(
            Long cuentaId,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            boolean forzarReproceso) {

        CuentaCorreoInternaDto cuenta = adminFeignClient.obtenerCuentaCorreoInterna(cuentaId);
        if (cuenta == null) {
            throw new IllegalArgumentException("No se encontró la cuenta de correo con ID: " + cuentaId);
        }

        LocalDate desdeEfectivo = fechaDesde != null ? fechaDesde : cuenta.getFechaInicioLectura();
        return sincronizarCuentaInternal(cuenta, desdeEfectivo, fechaHasta, forzarReproceso);
    }

    public List<CorreoProcesado> listarHistorialCuenta(Long cuentaId) {
        return correoProcesadoRepository.findTop100ByCuentaCorreoIdOrderByFechaProcesoDesc(cuentaId);
    }

    public Page<CorreoProcesado> listarHistorialPaginado(Long cuentaId, Map<String, String> filtros, Pageable pageable) {
        Specification<CorreoProcesado> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("cuentaCorreoId"), cuentaId));

            if (filtros != null) {
                String remitente = filtros.get("remitente");
                if (remitente != null && !remitente.isBlank()) {
                    predicates.add(cb.like(cb.upper(root.get("remitente")), "%" + remitente.trim().toUpperCase() + "%"));
                }

                String asunto = filtros.get("asunto");
                if (asunto != null && !asunto.isBlank()) {
                    predicates.add(cb.like(cb.upper(root.get("asunto")), "%" + asunto.trim().toUpperCase() + "%"));
                }

                String estado = filtros.get("estado");
                if (estado != null && !estado.isBlank()) {
                    predicates.add(cb.equal(cb.upper(root.get("estado")), estado.trim().toUpperCase()));
                }

                String respuesta = filtros.get("respuestaTexto");
                if (respuesta == null || respuesta.isBlank()) {
                    respuesta = filtros.get("respuestaEnviada");
                }
                if (respuesta != null && !respuesta.isBlank()) {
                    String r = respuesta.trim().toLowerCase();
                    if ("true".equals(r) || "si".equals(r) || "sí".equals(r)) {
                        predicates.add(cb.isTrue(root.get("respuestaEnviada")));
                    } else if ("false".equals(r) || "no".equals(r)) {
                        predicates.add(cb.or(cb.isFalse(root.get("respuestaEnviada")), cb.isNull(root.get("respuestaEnviada"))));
                    }
                }

                String detalle = filtros.get("detalle");
                if (detalle != null && !detalle.isBlank()) {
                    predicates.add(cb.like(cb.upper(root.get("detalle")), "%" + detalle.trim().toUpperCase() + "%"));
                }

                String cargueIdStr = filtros.get("cargueId");
                if (cargueIdStr != null && !cargueIdStr.isBlank()) {
                    try {
                        predicates.add(cb.equal(root.get("cargueId"), Long.parseLong(cargueIdStr.trim())));
                    } catch (NumberFormatException ignored) {
                        predicates.add(cb.disjunction());
                    }
                }

                String fechaTexto = filtros.get("fechaProcesoTexto");
                if (fechaTexto == null || fechaTexto.isBlank()) {
                    fechaTexto = filtros.get("fechaProceso");
                }
                if (fechaTexto != null && !fechaTexto.isBlank()) {
                    predicates.add(cb.like(
                            cb.function("TO_CHAR", String.class, root.get("fechaProceso"), cb.literal("YYYY-MM-DD HH24:MI:SS")),
                            "%" + fechaTexto.trim() + "%"));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return correoProcesadoRepository.findAll(spec, pageable);
    }

    private Map<String, Object> sincronizarCuentaInternal(
            CuentaCorreoInternaDto cuenta,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            boolean forzarReproceso) {

        Map<String, Object> resumen = new HashMap<>();
        if (Boolean.TRUE.equals(cuentasEnEjecucion.putIfAbsent(cuenta.getId(), Boolean.TRUE))) {
            resumen.put("ok", false);
            resumen.put("mensaje", "La cuenta " + cuenta.getCorreo() + " ya se encuentra sincronizando en este momento.");
            return resumen;
        }

        int leidos = 0;
        int procesados = 0;
        int errores = 0;
        int omitidos = 0;

        try {
            String protocoloImap = Boolean.TRUE.equals(cuenta.getUsarSsl()) ? "imaps" : "imap";
            Properties props = construirPropiedadesMail(cuenta, protocoloImap);
            Session session = Session.getInstance(props);

            String carpetaNombre = (cuenta.getCarpetaEntrada() != null && !cuenta.getCarpetaEntrada().isBlank())
                    ? cuenta.getCarpetaEntrada()
                    : "INBOX";

            try (Store store = session.getStore(protocoloImap)) {
                store.connect(cuenta.getHostImap(), cuenta.getPuertoImap(), cuenta.getUsuarioCorreo(),
                        cuenta.getPasswordPlano());

                Folder folder = store.getFolder(carpetaNombre);
                if (!folder.exists()) {
                    throw new IllegalStateException("La carpeta '" + carpetaNombre + "' no existe en el buzón.");
                }
                folder.open(Folder.READ_WRITE);

                Message[] mensajes = buscarMensajes(folder, cuenta, fechaDesde, forzarReproceso);
                UIDFolder uidFolder = (folder instanceof UIDFolder) ? (UIDFolder) folder : null;

                List<Message> mensajesParaProcesados = new ArrayList<>();
                List<Message> mensajesParaError = new ArrayList<>();

                for (Message msg : mensajes) {
                    LocalDateTime fechaCorreo = extraerFechaCorreo(msg);
                    if (!estaEnRangoFechas(fechaCorreo, fechaDesde, fechaHasta)) {
                        continue;
                    }

                    String asunto = decodificarTexto(msg.getSubject());
                    String remitente = extraerRemitente(msg);

                    if (!cumpleFiltrosTexto(cuenta, asunto, remitente)) {
                        continue;
                    }

                    long uid = uidFolder != null ? uidFolder.getUID(msg) : -1L;
                    String messageId = extraerMessageId(msg, uid, fechaCorreo);

                    Optional<CorreoProcesado> existenteOpt = correoProcesadoRepository
                            .findByCuentaCorreoIdAndMessageId(cuenta.getId(), messageId);

                    if (existenteOpt.isPresent()) {
                        CorreoProcesado existente = existenteOpt.get();
                        if ("PROCESADO".equals(existente.getEstado()) && cargueSigueActivo(existente.getCargueId())) {
                            continue;
                        }
                        if (!forzarReproceso) {
                            continue;
                        }
                    }

                    leidos++;
                    ResultadoCorreo resultado = procesarMensajeIndividual(
                            session, store, cuenta, msg, uid, messageId, remitente, asunto, fechaCorreo);

                    if ("PROCESADO".equals(resultado.estado)) {
                        procesados++;
                        msg.setFlag(Flags.Flag.SEEN, true);
                        mensajesParaProcesados.add(msg);
                    } else if ("ERROR".equals(resultado.estado)) {
                        errores++;
                        msg.setFlag(Flags.Flag.SEEN, true);
                        mensajesParaError.add(msg);
                    } else {
                        omitidos++;
                    }
                }

                moverMensajesSiAplica(store, folder, mensajesParaProcesados, cuenta.getCarpetaProcesados());
                moverMensajesSiAplica(store, folder, mensajesParaError, cuenta.getCarpetaError());

                folder.close(true);
            }

            String estadoGlobal = errores > 0 ? "CON_ERRORES" : (leidos == 0 ? "SIN_CORREOS" : "OK");
            String mensajeResumen = String.format(
                    "Sincronización finalizada (%s): %d revisados, %d cargados, %d con error, %d omitidos.",
                    cuenta.getCorreo(), leidos, procesados, errores, omitidos);

            actualizarEstadoEnAdmin(cuenta.getId(), estadoGlobal, mensajeResumen);

            resumen.put("ok", true);
            resumen.put("leidos", leidos);
            resumen.put("procesados", procesados);
            resumen.put("errores", errores);
            resumen.put("omitidos", omitidos);
            resumen.put("mensaje", mensajeResumen);
            return resumen;

        } catch (Exception e) {
            String msgError = "Error sincronizando " + cuenta.getCorreo() + ": "
                    + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            LOGGER.error("❌ {}", msgError, e);
            actualizarEstadoEnAdmin(cuenta.getId(), "ERROR", msgError);

            resumen.put("ok", false);
            resumen.put("leidos", leidos);
            resumen.put("procesados", procesados);
            resumen.put("errores", errores);
            resumen.put("omitidos", omitidos);
            resumen.put("mensaje", msgError);
            return resumen;
        } finally {
            cuentasEnEjecucion.remove(cuenta.getId());
        }
    }

    private Properties construirPropiedadesMail(CuentaCorreoInternaDto cuenta, String protocoloImap) {
        Properties props = new Properties();
        props.put("mail.store.protocol", protocoloImap);
        props.put("mail." + protocoloImap + ".host", cuenta.getHostImap());
        props.put("mail." + protocoloImap + ".port", String.valueOf(cuenta.getPuertoImap()));
        props.put("mail." + protocoloImap + ".ssl.enable", String.valueOf(Boolean.TRUE.equals(cuenta.getUsarSsl())));
        props.put("mail." + protocoloImap + ".connectiontimeout", "15000");
        props.put("mail." + protocoloImap + ".timeout", "30000");

        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.host", cuenta.getHostSmtp());
        props.put("mail.smtp.port", String.valueOf(cuenta.getPuertoSmtp()));
        if (cuenta.getPuertoSmtp() != null && cuenta.getPuertoSmtp() == 465) {
            props.put("mail.smtp.ssl.enable", "true");
        } else {
            props.put("mail.smtp.starttls.enable", "true");
        }
        props.put("mail.smtp.connectiontimeout", "15000");
        props.put("mail.smtp.timeout", "30000");
        return props;
    }

    private Message[] buscarMensajes(Folder folder, CuentaCorreoInternaDto cuenta, LocalDate fechaDesde,
            boolean forzarReproceso) throws Exception {

        List<SearchTerm> terms = new ArrayList<>();
        if (!forzarReproceso && Boolean.TRUE.equals(cuenta.getSoloNoLeidos())) {
            terms.add(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
        }
        if (fechaDesde != null) {
            Date desdeDate = Date.from(fechaDesde.atStartOfDay(ZoneId.systemDefault()).toInstant());
            terms.add(new ReceivedDateTerm(ComparisonTerm.GE, desdeDate));
        }

        if (terms.isEmpty()) {
            return folder.getMessages();
        }
        if (terms.size() == 1) {
            return folder.search(terms.get(0));
        }
        return folder.search(new AndTerm(terms.toArray(new SearchTerm[0])));
    }

    private boolean estaEnRangoFechas(LocalDateTime fechaCorreo, LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaCorreo == null) {
            return true;
        }
        LocalDate fecha = fechaCorreo.toLocalDate();
        if (fechaDesde != null && fecha.isBefore(fechaDesde)) {
            return false;
        }
        if (fechaHasta != null && fecha.isAfter(fechaHasta)) {
            return false;
        }
        return true;
    }

    private boolean cumpleFiltrosTexto(CuentaCorreoInternaDto cuenta, String asunto, String remitente) {
        if (cuenta.getFiltroAsunto() != null && !cuenta.getFiltroAsunto().isBlank()) {
            String f = cuenta.getFiltroAsunto().trim().toLowerCase();
            if (asunto == null || !asunto.toLowerCase().contains(f)) {
                return false;
            }
        }
        if (cuenta.getFiltroRemitente() != null && !cuenta.getFiltroRemitente().isBlank()) {
            String f = cuenta.getFiltroRemitente().trim().toLowerCase();
            if (remitente == null || !remitente.toLowerCase().contains(f)) {
                return false;
            }
        }
        return true;
    }

    private boolean cargueSigueActivo(Long cargueId) {
        if (cargueId == null) {
            return false;
        }
        return cargueRepository.findById(cargueId).map(c -> c.getDeletedAt() == null).orElse(false);
    }

    private ResultadoCorreo procesarMensajeIndividual(
            Session session,
            Store store,
            CuentaCorreoInternaDto cuenta,
            Message msg,
            long uid,
            String messageId,
            String remitente,
            String asunto,
            LocalDateTime fechaCorreo) {

        CorreoProcesado registro = correoProcesadoRepository
                .findByCuentaCorreoIdAndMessageId(cuenta.getId(), messageId)
                .orElseGet(CorreoProcesado::new);

        registro.setCuentaCorreoId(cuenta.getId());
        registro.setNit(cuenta.getNit());
        registro.setMessageId(messageId);
        registro.setUidImap(uid >= 0 ? uid : null);
        registro.setRemitente(recortar(remitente, 250));
        registro.setAsunto(recortar(asunto, 500));
        registro.setFechaCorreo(fechaCorreo);
        registro.setFechaProceso(LocalDateTime.now());

        List<AdjuntoCorreo> adjuntos = new ArrayList<>();
        try {
            extraerAdjuntosRecursivo(msg, adjuntos);
        } catch (Exception e) {
            String msgErr = "No fue posible leer los adjuntos del correo: " + e.getMessage();
            boolean respondido = intentarResponderError(session, cuenta, msg, remitente, asunto, List.of(msgErr));
            registro.setEstado("ERROR");
            registro.setCantidadAdjuntos(0);
            registro.setRespuestaEnviada(respondido);
            registro.setDetalle(recortar(msgErr, 2000));
            correoProcesadoRepository.save(registro);
            return new ResultadoCorreo("ERROR", msgErr);
        }

        if (adjuntos.isEmpty()) {
            registro.setEstado("OMITIDO");
            registro.setCantidadAdjuntos(0);
            registro.setRespuestaEnviada(false);
            registro.setDetalle("El correo no contiene archivos adjuntos de facturación.");
            correoProcesadoRepository.save(registro);
            return new ResultadoCorreo("OMITIDO", registro.getDetalle());
        }

        boolean tieneArchivoFacturacion = adjuntos.stream().anyMatch(a -> {
            String ext = StringUtils.getFilenameExtension(a.nombre);
            return ext != null && (ext.equalsIgnoreCase("zip") || ext.equalsIgnoreCase("xml") || ext.equalsIgnoreCase("pdf"));
        });

        if (!tieneArchivoFacturacion) {
            registro.setEstado("OMITIDO");
            registro.setCantidadAdjuntos(adjuntos.size());
            registro.setRespuestaEnviada(false);
            registro.setDetalle("Los adjuntos del correo no corresponden a archivos .zip, .xml ni .pdf.");
            correoProcesadoRepository.save(registro);
            return new ResultadoCorreo("OMITIDO", registro.getDetalle());
        }

        File zipNormalizado = null;
        Cargue savedCargue = null;
        try {
            File carpetaDestino = new File(rutaStorage);
            if (!carpetaDestino.exists()) {
                carpetaDestino.mkdirs();
            }

            String nombreZip = String.format("CORREO_%s_%s.zip",
                    cuenta.getNit() != null ? cuenta.getNit().replaceAll("[^a-zA-Z0-9_-]", "") : "SN",
                    UUID.randomUUID().toString().substring(0, 8));
            zipNormalizado = new File(carpetaDestino, nombreZip);

            empaquetarAdjuntosEnZip(adjuntos, zipNormalizado);

            Cargue cargue = new Cargue();
            cargue.setNombreArchivo(nombreZip);
            cargue.setUsuario(cuenta.getNit());
            cargue.setNitPrestador(cuenta.getNit());
            cargue.setCodigoMovimiento(cuenta.getCodigoMovimiento());
            cargue.setOrigen("CORREO");
            cargue.setCuentaCorreoId(cuenta.getId());
            cargue.setRemitenteCorreo(recortar(remitente, 200));
            cargue.setAsuntoCorreo(recortar(asunto, 500));
            cargue.setCreatedAt(LocalDateTime.now());
            cargue.setExiteError(false);
            cargue.setNumeroRegistro(0);

            savedCargue = cargueService.save(cargue);

            JobExecution execution = cargueService.runBatchJobSynchronously(zipNormalizado, savedCargue, false);
            List<ErrorCargue> erroresBatch = errorCargueRepository.findByCargueId(savedCargue.getId());

            if (execution.getStatus() == BatchStatus.COMPLETED && erroresBatch.isEmpty()) {
                registro.setEstado("PROCESADO");
                registro.setCantidadAdjuntos(adjuntos.size());
                registro.setCargueId(savedCargue.getId());
                registro.setRespuestaEnviada(false);
                registro.setDetalle("Cargue #" + savedCargue.getId() + " procesado correctamente.");
                correoProcesadoRepository.save(registro);
                return new ResultadoCorreo("PROCESADO", registro.getDetalle());
            }

            savedCargue.setExiteError(true);
            cargueRepository.save(savedCargue);

            List<String> mensajesError = new ArrayList<>();
            for (ErrorCargue err : erroresBatch) {
                mensajesError.add(err.getError());
            }
            if (mensajesError.isEmpty() && execution.getAllFailureExceptions() != null) {
                for (Throwable t : execution.getAllFailureExceptions()) {
                    if (t.getMessage() != null && !t.getMessage().isBlank()) {
                        mensajesError.add(t.getMessage());
                    }
                }
            }
            if (mensajesError.isEmpty()) {
                mensajesError.add("El lote de validación finalizó con errores y no se cargaron facturas.");
            }

            boolean respondido = intentarResponderError(session, cuenta, msg, remitente, asunto, mensajesError);

            String detalle = String.join(" | ", mensajesError);
            registro.setEstado("ERROR");
            registro.setCantidadAdjuntos(adjuntos.size());
            registro.setCargueId(savedCargue.getId());
            registro.setRespuestaEnviada(respondido);
            registro.setDetalle(recortar(detalle, 2000));
            correoProcesadoRepository.save(registro);
            return new ResultadoCorreo("ERROR", detalle);

        } catch (Exception e) {
            if (zipNormalizado != null && zipNormalizado.exists()) {
                try {
                    Files.deleteIfExists(zipNormalizado.toPath());
                } catch (Exception ignored) {}
            }
            if (savedCargue != null && savedCargue.getId() != null) {
                savedCargue.setExiteError(true);
                cargueRepository.save(savedCargue);
            }

            String errMsg = e.getMessage() != null ? e.getMessage() : "Error procesando adjuntos del correo.";
            boolean respondido = intentarResponderError(session, cuenta, msg, remitente, asunto, List.of(errMsg));

            registro.setEstado("ERROR");
            registro.setCantidadAdjuntos(adjuntos.size());
            registro.setCargueId(savedCargue != null ? savedCargue.getId() : null);
            registro.setRespuestaEnviada(respondido);
            registro.setDetalle(recortar(errMsg, 2000));
            correoProcesadoRepository.save(registro);
            return new ResultadoCorreo("ERROR", errMsg);
        }
    }

    private void extraerAdjuntosRecursivo(Part part, List<AdjuntoCorreo> destino) throws Exception {
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                extraerAdjuntosRecursivo(mp.getBodyPart(i), destino);
            }
            return;
        }

        if (part.isMimeType("message/rfc822") && part.getContent() instanceof Part nestedPart) {
            extraerAdjuntosRecursivo(nestedPart, destino);
            return;
        }

        String rawFileName = part.getFileName();
        String disposition = part.getDisposition();
        if (rawFileName == null || rawFileName.isBlank()) {
            return;
        }

        String fileName = MimeUtility.decodeText(rawFileName).trim();
        String ext = StringUtils.getFilenameExtension(fileName);
        String[] contentId = part.getHeader("Content-ID");
        boolean esInline = Part.INLINE.equalsIgnoreCase(disposition) || (contentId != null && contentId.length > 0);

        // Ignorar imágenes inline de firmas de correo (logo.png, firma.jpg, etc.)
        if (esInline && ext != null && EXTENSIONES_IMAGEN_FIRMA.contains(ext.toLowerCase())) {
            return;
        }
        // También ignorar archivos de firma digital o imágenes pequeñas cuando no vienen como factura
        if (ext != null && EXTENSIONES_IMAGEN_FIRMA.contains(ext.toLowerCase())) {
            return;
        }

        try (InputStream is = part.getInputStream(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            is.transferTo(baos);
            destino.add(new AdjuntoCorreo(fileName, baos.toByteArray()));
        }
    }

    private void empaquetarAdjuntosEnZip(List<AdjuntoCorreo> adjuntos, File destinoZip) throws Exception {
        Set<String> nombresUsados = new HashSet<>();

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(destinoZip))) {
            for (AdjuntoCorreo adj : adjuntos) {
                String ext = StringUtils.getFilenameExtension(adj.nombre);
                if (ext != null && ext.equalsIgnoreCase("zip")) {
                    copiarEntradasZip(adj.contenido, zos, nombresUsados, 0);
                } else {
                    agregarEntradaZipUnica(zos, nombresUsados, adj.nombre, adj.contenido);
                }
            }
        }
    }

    private void copiarEntradasZip(byte[] zipBytes, ZipOutputStream zos, Set<String> nombresUsados, int nivel)
            throws Exception {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory() || entry.getName().contains("__MACOSX")) {
                    zis.closeEntry();
                    continue;
                }

                String nombreSimple = new File(entry.getName()).getName();
                if (nombreSimple.isBlank()) {
                    zis.closeEntry();
                    continue;
                }

                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                zis.transferTo(buffer);
                byte[] contenidoEntry = buffer.toByteArray();
                zis.closeEntry();

                String ext = StringUtils.getFilenameExtension(nombreSimple);
                if (nivel < 1 && ext != null && ext.equalsIgnoreCase("zip")) {
                    copiarEntradasZip(contenidoEntry, zos, nombresUsados, nivel + 1);
                } else {
                    agregarEntradaZipUnica(zos, nombresUsados, nombreSimple, contenidoEntry);
                }
            }
        }
    }

    private void agregarEntradaZipUnica(ZipOutputStream zos, Set<String> nombresUsados, String nombre, byte[] data)
            throws Exception {
        String nombreLimpio = new File(nombre).getName();
        String candidato = nombreLimpio;
        int idx = 1;
        while (nombresUsados.contains(candidato.toLowerCase())) {
            String base = StringUtils.stripFilenameExtension(nombreLimpio);
            String ext = StringUtils.getFilenameExtension(nombreLimpio);
            candidato = (ext != null && !ext.isBlank()) ? (base + "_" + idx + "." + ext) : (base + "_" + idx);
            idx++;
        }
        nombresUsados.add(candidato.toLowerCase());

        zos.putNextEntry(new ZipEntry(candidato));
        zos.write(data);
        zos.closeEntry();
    }

    private boolean intentarResponderError(
            Session session,
            CuentaCorreoInternaDto cuenta,
            Message originalMsg,
            String remitente,
            String asunto,
            List<String> errores) {

        if (!Boolean.TRUE.equals(cuenta.getResponderErrores())) {
            return false;
        }
        if (remitente == null || remitente.isBlank() || remitente.equalsIgnoreCase(cuenta.getCorreo())) {
            return false;
        }

        try {
            MimeMessage reply = (MimeMessage) originalMsg.reply(false);
            reply.setFrom(new InternetAddress(cuenta.getCorreo()));
            reply.setSubject("Re: " + (asunto != null ? asunto : "Soportes de facturación electrónica")
                    + " [Validación de soportes]");

            StringBuilder body = new StringBuilder();
            body.append("Cordial saludo,\n\n");
            body.append("No fue posible cargar las facturas enviadas en este correo. ");
            body.append("Por favor verifique los archivos adjuntos (es obligatorio el par XML y PDF por cada factura y cumplir con las validaciones del sistema) y vuelva a enviarlos.\n\n");
            body.append("Detalle encontrado:\n");
            for (String err : errores) {
                body.append(" - ").append(err).append("\n");
            }
            body.append("\nNo se cargó ninguna factura de este correo.\n\n");
            body.append("Atentamente,\nSistema Gestor FE");

            reply.setText(body.toString(), "UTF-8");

            try (Transport transport = session.getTransport("smtp")) {
                transport.connect(cuenta.getHostSmtp(), cuenta.getPuertoSmtp(), cuenta.getUsuarioCorreo(),
                        cuenta.getPasswordPlano());
                transport.sendMessage(reply, reply.getAllRecipients());
            }
            LOGGER.info("✉️ Respuesta automática de validación enviada a {}", remitente);
            return true;
        } catch (Exception e) {
            LOGGER.warn("⚠️ No se pudo enviar respuesta automática a {}: {}", remitente, e.getMessage());
            return false;
        }
    }

    private void moverMensajesSiAplica(Store store, Folder origen, List<Message> mensajes, String carpetaDestinoNombre) {
        if (mensajes.isEmpty() || carpetaDestinoNombre == null || carpetaDestinoNombre.isBlank()) {
            return;
        }
        if (carpetaDestinoNombre.equalsIgnoreCase(origen.getFullName())
                || carpetaDestinoNombre.equalsIgnoreCase(origen.getName())) {
            return;
        }
        try {
            Folder destino = store.getFolder(carpetaDestinoNombre.trim());
            if (!destino.exists()) {
                destino.create(Folder.HOLDS_MESSAGES);
            }
            Message[] arr = mensajes.toArray(new Message[0]);
            origen.copyMessages(arr, destino);
            for (Message m : arr) {
                m.setFlag(Flags.Flag.DELETED, true);
            }
        } catch (Exception e) {
            LOGGER.warn("⚠️ No se pudieron mover mensajes a la carpeta '{}': {}", carpetaDestinoNombre, e.getMessage());
        }
    }

    private void actualizarEstadoEnAdmin(Long cuentaId, String estado, String mensaje) {
        try {
            EstadoSincronizacionDto dto = new EstadoSincronizacionDto();
            dto.setUltimaEjecucion(LocalDateTime.now());
            dto.setUltimoEstado(estado);
            dto.setUltimoMensaje(recortar(mensaje, 950));
            adminFeignClient.actualizarEstadoSincronizacion(cuentaId, dto);
        } catch (Exception e) {
            LOGGER.warn("⚠️ No se pudo actualizar estado de sincronización en admin-service: {}", e.getMessage());
        }
    }

    private LocalDateTime extraerFechaCorreo(Message msg) {
        try {
            Date date = msg.getReceivedDate() != null ? msg.getReceivedDate() : msg.getSentDate();
            if (date != null) {
                return LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), ZoneId.systemDefault());
            }
        } catch (Exception ignored) {}
        return LocalDateTime.now();
    }

    private String extraerRemitente(Message msg) {
        try {
            Address[] from = msg.getFrom();
            if (from != null && from.length > 0) {
                if (from[0] instanceof InternetAddress ia) {
                    return ia.getAddress();
                }
                return from[0].toString();
            }
        } catch (Exception ignored) {}
        return "";
    }

    private String extraerMessageId(Message msg, long uid, LocalDateTime fecha) {
        try {
            String[] hdr = msg.getHeader("Message-ID");
            if (hdr != null && hdr.length > 0 && hdr[0] != null && !hdr[0].isBlank()) {
                return recortar(hdr[0].trim(), 490);
            }
        } catch (Exception ignored) {}
        return "UID-" + uid + "-" + (fecha != null ? fecha.toString() : System.currentTimeMillis());
    }

    private String decodificarTexto(String txt) {
        if (txt == null) {
            return "";
        }
        try {
            return MimeUtility.decodeText(txt);
        } catch (Exception e) {
            return txt;
        }
    }

    private String recortar(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }

    private record AdjuntoCorreo(String nombre, byte[] contenido) {}

    private record ResultadoCorreo(String estado, String detalle) {}

}
