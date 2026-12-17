package com.gestor_fe.core.step;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;

import com.gestor_fe.core.dto.CarguePagoResultadoDto;
import com.gestor_fe.core.entity.DetalleCarguePago;
import com.gestor_fe.core.entity.Documento;
import com.gestor_fe.core.entity.Factura;
import com.gestor_fe.core.entity.Gestion;
import com.gestor_fe.core.repository.DetalleCarguePagoRepository;
import com.gestor_fe.core.repository.DocumentoRepository;
import com.gestor_fe.core.repository.FacturaRepository;
import com.gestor_fe.core.repository.GestionRepository;

public class CarguePagoWriter implements ItemWriter<CarguePagoResultadoDto> {

    private final FacturaRepository facturaRepository;
    private final DocumentoRepository documentoRepository;
    private final GestionRepository gestionRepository;
    private final DetalleCarguePagoRepository detalleCarguePagoRepository;
    private final String rutaStorageValidos;
    private final String usuario;

    public CarguePagoWriter(
            FacturaRepository facturaRepository,
            DocumentoRepository documentoRepository,
            GestionRepository gestionRepository,
            DetalleCarguePagoRepository detalleCarguePagoRepository,
            String rutaStorageValidos,
            String usuario) {
        this.facturaRepository = facturaRepository;
        this.documentoRepository = documentoRepository;
        this.gestionRepository = gestionRepository;
        this.detalleCarguePagoRepository = detalleCarguePagoRepository;
        this.rutaStorageValidos = rutaStorageValidos;
        this.usuario = (usuario != null && !usuario.isBlank()) ? usuario.trim() : "SISTEMA";
    }

    @Override
    public void write(Chunk<? extends CarguePagoResultadoDto> chunk) throws Exception {
        List<DetalleCarguePago> detallesAGuardar = new ArrayList<>();

        for (CarguePagoResultadoDto item : chunk) {
            if (item == null || item.getDetalle() == null) {
                continue;
            }

            DetalleCarguePago detalle = item.getDetalle();

            if ("CARGADO".equals(detalle.getEstado()) && item.getFacturaId() != null && item.getContenidoBytes() != null) {
                try {
                    String nitCarpeta = item.getNitFactura().replaceAll("[\\\\/:*?\"<>|]", "_").trim();
                    String numFacturaCarpeta = item.getNumeroFacturaReal().replaceAll("[\\\\/:*?\"<>|]", "_").trim();
                    Path directorioFactura = Paths.get(rutaStorageValidos, nitCarpeta, numFacturaCarpeta);

                    if (!Files.exists(directorioFactura)) {
                        Files.createDirectories(directorioFactura);
                    }

                    String prefijo = "TB".equalsIgnoreCase(detalle.getTipoSoporte()) ? "TB_" : "PAGO_";
                    String nombreOriginal = detalle.getNombreArchivo();
                    if (nombreOriginal.length() > 200) {
                        nombreOriginal = nombreOriginal.substring(0, 200);
                    }
                    String nombreUnico = UUID.randomUUID() + "_" + prefijo + nombreOriginal;
                    Path destinoFinal = directorioFactura.resolve(nombreUnico);

                    Files.write(destinoFinal, item.getContenidoBytes());

                    Factura facturaRef = facturaRepository.getReferenceById(item.getFacturaId());

                    Documento doc = new Documento();
                    doc.setNombreOriginal(nombreOriginal);
                    doc.setRuta(destinoFinal.toString());
                    doc.setTamano((long) item.getContenidoBytes().length);
                    doc.setCodigoEstado("01");
                    doc.setCodigoExtension(item.getCodigoExtension() != null ? item.getCodigoExtension() : "02");
                    doc.setCodigoTipo("08");
                    doc.setFactura(facturaRef);
                    documentoRepository.save(doc);

                    Gestion gestion = new Gestion();
                    gestion.setFactura(facturaRef);
                    gestion.setFaseId(item.getFaseIdFactura() != null ? item.getFaseIdFactura() : 4L);
                    gestion.setAccion("CARGUE_TB_CP");
                    gestion.setEstadoResultado(item.getEstadoFactura() != null ? item.getEstadoFactura() : "PENDIENTE");
                    gestion.setUsuario(usuario);
                    gestion.setObservacion(String.format(
                            "Cargue masivo soporte %s (Identificador: %s) - Archivo: %s",
                            detalle.getTipoSoporte(),
                            detalle.getIdentificador() != null ? detalle.getIdentificador() : "N/A",
                            nombreOriginal));
                    gestionRepository.save(gestion);

                } catch (Exception ex) {
                    detalle.setEstado("ERROR");
                    detalle.setMensaje("Error al guardar soporte en disco/BD: " + ex.getMessage());
                }
            }

            detallesAGuardar.add(detalle);
        }

        if (!detallesAGuardar.isEmpty()) {
            detalleCarguePagoRepository.saveAll(detallesAGuardar);
        }
    }
}
