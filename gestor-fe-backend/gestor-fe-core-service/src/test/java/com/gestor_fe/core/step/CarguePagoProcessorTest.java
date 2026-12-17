package com.gestor_fe.core.step;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.gestor_fe.core.client.AdminFeignClient;
import com.gestor_fe.core.dto.CarguePagoResultadoDto;
import com.gestor_fe.core.dto.SoportePagoZipItemDto;
import com.gestor_fe.core.entity.Documento;
import com.gestor_fe.core.entity.Factura;
import com.gestor_fe.core.repository.DocumentoRepository;
import com.gestor_fe.core.repository.FacturaRepository;
import com.gestor_fe.core.util.SoportePagoFilenameValidator;

class CarguePagoProcessorTest {

    private FacturaRepository facturaRepository;
    private DocumentoRepository documentoRepository;
    private AdminFeignClient adminFeignClient;
    private CarguePagoProcessor processor;

    @BeforeEach
    void setUp() {
        facturaRepository = mock(FacturaRepository.class);
        documentoRepository = mock(DocumentoRepository.class);
        adminFeignClient = mock(AdminFeignClient.class);
        when(adminFeignClient.obtenerConfiguracionesPorFase(4L)).thenReturn(List.of());
        processor = new CarguePagoProcessor(10L, facturaRepository, documentoRepository, adminFeignClient);
    }

    private Factura buildFactura(Long id, String nit, String numeroFactura, Long faseId, String estado) {
        Factura f = new Factura();
        f.setId(id);
        f.setNit(nit);
        f.setNumeroFactura(numeroFactura);
        f.setFaseId(faseId);
        f.setEstado(estado);
        return f;
    }

    private SoportePagoZipItemDto pdfItem(String nombre) {
        return new SoportePagoZipItemDto(nombre, nombre, 128L, "%PDF-1.4 mock".getBytes(), null);
    }

    @Test
    void aceptaTbYCpCuandoFacturaNoTieneSoportesYRechazaDuplicadoEnMismoZip() {
        Factura f = buildFactura(1L, "814000337", "FEMM290", 4L, "IMPUESTOS VERIFICADOS");
        when(facturaRepository.findByNitAndNumeroFacturaIgnoreCaseAndDeletedAtIsNull("814000337", "FEMM290"))
                .thenReturn(List.of(f));
        when(documentoRepository.findByFacturaIdAndDeletedAtIsNull(1L)).thenReturn(List.of());

        CarguePagoResultadoDto resTb = processor.process(pdfItem("814000337-FEMM290-TB-222.pdf"));
        CarguePagoResultadoDto resCp = processor.process(pdfItem("814000337-FEMM290-CP-123.pdf"));
        CarguePagoResultadoDto resTbDup = processor.process(pdfItem("814000337-FEMM290-TB-999.pdf"));

        assertEquals("CARGADO", resTb.getDetalle().getEstado());
        assertEquals("TB", resTb.getDetalle().getTipoSoporte());
        assertEquals("222", resTb.getDetalle().getIdentificador());

        assertEquals("CARGADO", resCp.getDetalle().getEstado());
        assertEquals("CP", resCp.getDetalle().getTipoSoporte());

        assertEquals("ERROR", resTbDup.getDetalle().getEstado());
    }

    @Test
    void siYaTieneTbSoloPermiteCpYRechazaTb() {
        Factura f = buildFactura(2L, "814000337", "FE-291", 4L, "IMPUESTOS VERIFICADOS");
        Documento docTb = new Documento();
        docTb.setRuta("C:/soportes/uuid_TB_existente.pdf");

        when(facturaRepository.findByNitAndNumeroFacturaIgnoreCaseAndDeletedAtIsNull("814000337", "FE-291"))
                .thenReturn(List.of(f));
        when(documentoRepository.findByFacturaIdAndDeletedAtIsNull(2L)).thenReturn(List.of(docTb));

        CarguePagoResultadoDto resTb = processor.process(pdfItem("814000337-FE-291-TB-111.pdf"));
        CarguePagoResultadoDto resCp = processor.process(pdfItem("814000337-FE-291-CP-333.pdf"));

        assertEquals("ERROR", resTb.getDetalle().getEstado());
        assertEquals("CARGADO", resCp.getDetalle().getEstado());
        assertEquals("FE-291", resCp.getDetalle().getNumeroFactura());
    }

    @Test
    void rechazaSiFacturaYaTieneAmbosSoportesONoExisteOEstaPagada() {
        Factura fCompleta = buildFactura(3L, "900111222", "FV10", 4L, "IMPUESTOS VERIFICADOS");
        Documento docTb = new Documento();
        docTb.setRuta("C:/soportes/a_TB_1.pdf");
        Documento docCp = new Documento();
        docCp.setRuta("C:/soportes/b_PAGO_1.pdf");

        when(facturaRepository.findByNitAndNumeroFacturaIgnoreCaseAndDeletedAtIsNull("900111222", "FV10"))
                .thenReturn(List.of(fCompleta));
        when(documentoRepository.findByFacturaIdAndDeletedAtIsNull(3L)).thenReturn(List.of(docTb, docCp));

        Factura fPagada = buildFactura(4L, "900111222", "FV11", 4L, "PAGADO");
        when(facturaRepository.findByNitAndNumeroFacturaIgnoreCaseAndDeletedAtIsNull("900111222", "FV11"))
                .thenReturn(List.of(fPagada));

        when(facturaRepository.findByNitAndNumeroFacturaIgnoreCaseAndDeletedAtIsNull("900111222", "NOEXISTE"))
                .thenReturn(List.of());

        CarguePagoResultadoDto r1 = processor.process(pdfItem("900111222-FV10-TB-01.pdf"));
        CarguePagoResultadoDto r2 = processor.process(pdfItem("900111222-FV11-CP-02.pdf"));
        CarguePagoResultadoDto r3 = processor.process(pdfItem("900111222-NOEXISTE-TB-03.pdf"));
        CarguePagoResultadoDto r4 = processor.process(pdfItem("formato_invalido.pdf"));

        assertEquals("ERROR", r1.getDetalle().getEstado());
        assertEquals("ERROR", r2.getDetalle().getEstado());
        assertEquals("ERROR", r3.getDetalle().getEstado());
        assertEquals("ERROR", r4.getDetalle().getEstado());
        assertNotNull(r4.getDetalle().getMensaje());
    }

    @Test
    void validadorIndividualExigeNitFacturaYTipoExacto() {
        assertDoesNotThrow(() -> SoportePagoFilenameValidator.validateForFacturaAndTipo(
                "814000337-FEMM290-TB-222.pdf", "814000337", "FEMM290", "TB"));
        assertDoesNotThrow(() -> SoportePagoFilenameValidator.validateForFacturaAndTipo(
                "814000337-FEMM290-CP-123.pdf", "814000337", "FEMM290", "CP"));

        assertThrows(IllegalArgumentException.class, () -> SoportePagoFilenameValidator.validateForFacturaAndTipo(
                "814000337-FEMM290-CP-123.pdf", "814000337", "FEMM290", "TB"));
        assertThrows(IllegalArgumentException.class, () -> SoportePagoFilenameValidator.validateForFacturaAndTipo(
                "999999999-FEMM290-TB-222.pdf", "814000337", "FEMM290", "TB"));
        assertThrows(IllegalArgumentException.class, () -> SoportePagoFilenameValidator.validateForFacturaAndTipo(
                "814000337-OTRA-TB-222.pdf", "814000337", "FEMM290", "TB"));
    }
}
