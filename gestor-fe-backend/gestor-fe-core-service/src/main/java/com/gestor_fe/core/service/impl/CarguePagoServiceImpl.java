package com.gestor_fe.core.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gestor_fe.core.entity.CarguePago;
import com.gestor_fe.core.entity.DetalleCarguePago;
import com.gestor_fe.core.repository.CarguePagoRepository;
import com.gestor_fe.core.repository.DetalleCarguePagoRepository;
import com.gestor_fe.core.service.CarguePagoService;

@Service
public class CarguePagoServiceImpl implements CarguePagoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarguePagoServiceImpl.class);
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CarguePagoRepository carguePagoRepository;
    private final DetalleCarguePagoRepository detalleCarguePagoRepository;
    private final JobLauncher jobLauncher;
    private final Job procesarLotePagosJob;

    public CarguePagoServiceImpl(
            CarguePagoRepository carguePagoRepository,
            DetalleCarguePagoRepository detalleCarguePagoRepository,
            JobLauncher jobLauncher,
            @Qualifier("procesarLotePagosJob") Job procesarLotePagosJob) {
        this.carguePagoRepository = carguePagoRepository;
        this.detalleCarguePagoRepository = detalleCarguePagoRepository;
        this.jobLauncher = jobLauncher;
        this.procesarLotePagosJob = procesarLotePagosJob;
    }

    @Override
    @Transactional
    public CarguePago save(CarguePago carguePago) {
        return carguePagoRepository.save(carguePago);
    }

    @Override
    @Async("taskExecutor")
    public void runBatchJobAsynchronously(File fileToImport, CarguePago carguePago) {
        try {
            JobParameters params = new JobParametersBuilder()
                    .addString("fullPathFileName", fileToImport.getAbsolutePath())
                    .addLong("carguePagoId", carguePago.getId())
                    .addString("nombreArchivo", carguePago.getNombreArchivo())
                    .addString("usuario", carguePago.getUsuario() != null ? carguePago.getUsuario() : "SISTEMA")
                    .addLong("timestamp", System.currentTimeMillis())
                    .toJobParameters();

            jobLauncher.run(procesarLotePagosJob, params);
        } catch (Exception e) {
            LOGGER.error("❌ Error crítico ejecutando Job de Cargue TB/CP ID {}: {}", carguePago.getId(), e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CarguePago> findCarguesSegunRol(String usuario, List<String> roles, Pageable pageable) {
        boolean esGestorGlobal = roles != null && roles.stream().anyMatch(rol ->
                rol.equalsIgnoreCase("admin") ||
                rol.equalsIgnoreCase("gestor-fe-admin") ||
                rol.equalsIgnoreCase("gestor-fe-cargue") ||
                rol.equalsIgnoreCase("gestor-fe-f4-pp"));

        if (esGestorGlobal || usuario == null || usuario.isBlank()) {
            return carguePagoRepository.findByDeletedAtIsNull(pageable);
        }
        return carguePagoRepository.findByUsuarioIgnoreCaseAndDeletedAtIsNull(usuario.trim(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarguePago> buscarActivosPorTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        return carguePagoRepository.buscarActivosPorTexto(texto.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DetalleCarguePago> obtenerDetalle(Long carguePagoId) {
        return detalleCarguePagoRepository.findByCarguePagoIdOrderByIdAsc(carguePagoId);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarExcelResumen(Long carguePagoId) throws IOException {
        CarguePago carguePago = carguePagoRepository.findById(carguePagoId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el cargue TB/CP con ID: " + carguePagoId));

        List<DetalleCarguePago> detalles = detalleCarguePagoRepository.findByCarguePagoIdOrderByIdAsc(carguePagoId);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Resumen Cargue TB-CP");

            CellStyle titleStyle = crearEstiloTitulo(workbook);
            CellStyle metaLabelStyle = crearEstiloMetaLabel(workbook);
            CellStyle metaValueStyle = crearEstiloBorde(workbook, IndexedColors.WHITE.getIndex(), false, IndexedColors.BLACK.getIndex());
            CellStyle headerStyle = crearEstiloEncabezado(workbook);
            CellStyle okStyle = crearEstiloBorde(workbook, IndexedColors.LIGHT_GREEN.getIndex(), true, IndexedColors.DARK_GREEN.getIndex());
            CellStyle errStyle = crearEstiloBorde(workbook, IndexedColors.ROSE.getIndex(), true, IndexedColors.DARK_RED.getIndex());
            CellStyle rowStyle = crearEstiloBorde(workbook, IndexedColors.WHITE.getIndex(), false, IndexedColors.BLACK.getIndex());

            // Fila 0: Título
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("RESUMEN DE CARGUE MASIVO DE SOPORTES TB / CP (#" + carguePago.getId() + ")");
            titleCell.setCellStyle(titleStyle);

            // Filas 1-3: Metadatos resumen
            Row r1 = sheet.createRow(1);
            setMetaPair(r1, 0, "Archivo ZIP:", carguePago.getNombreArchivo(), metaLabelStyle, metaValueStyle);
            setMetaPair(r1, 2, "Estado Cargue:", carguePago.getEstado(), metaLabelStyle, metaValueStyle);
            setMetaPair(r1, 4, "Usuario:", carguePago.getUsuario() != null ? carguePago.getUsuario() : "", metaLabelStyle, metaValueStyle);

            Row r2 = sheet.createRow(2);
            setMetaPair(r2, 0, "Total Archivos:", String.valueOf(carguePago.getTotalArchivos() != null ? carguePago.getTotalArchivos() : 0), metaLabelStyle, metaValueStyle);
            setMetaPair(r2, 2, "Soportes Cargados:", String.valueOf(carguePago.getSoportesCargados() != null ? carguePago.getSoportesCargados() : 0), metaLabelStyle, metaValueStyle);
            setMetaPair(r2, 4, "Cantidad Errores:", String.valueOf(carguePago.getCantidadErrores() != null ? carguePago.getCantidadErrores() : 0), metaLabelStyle, metaValueStyle);

            Row r3 = sheet.createRow(3);
            String fechaTxt = carguePago.getCreatedAt() != null ? carguePago.getCreatedAt().format(FECHA_FMT) : "";
            setMetaPair(r3, 0, "Fecha Cargue:", fechaTxt, metaLabelStyle, metaValueStyle);

            // Fila 5: Encabezado tabla detalle
            String[] headers = {"#", "Archivo PDF", "NIT", "No. Factura", "Tipo", "Identificador", "Estado", "Detalle / Motivo"};
            Row headerRow = sheet.createRow(5);
            headerRow.setHeightInPoints(22);
            for (int i = 0; i < headers.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
            }

            // Filas de detalle
            int rowIdx = 6;
            int seq = 1;
            for (DetalleCarguePago d : detalles) {
                Row row = sheet.createRow(rowIdx++);
                boolean esExito = "CARGADO".equalsIgnoreCase(d.getEstado());

                createStyledCell(row, 0, String.valueOf(seq++), rowStyle);
                createStyledCell(row, 1, nullSafe(d.getNombreArchivo()), rowStyle);
                createStyledCell(row, 2, nullSafe(d.getNit()), rowStyle);
                createStyledCell(row, 3, nullSafe(d.getNumeroFactura()), rowStyle);
                createStyledCell(row, 4, nullSafe(d.getTipoSoporte()), rowStyle);
                createStyledCell(row, 5, nullSafe(d.getIdentificador()), rowStyle);
                createStyledCell(row, 6, nullSafe(d.getEstado()), esExito ? okStyle : errStyle);
                createStyledCell(row, 7, nullSafe(d.getMensaje()), rowStyle);
            }

            // Anchos cómodos por columna
            sheet.setColumnWidth(0, 6 * 256);
            sheet.setColumnWidth(1, 36 * 256);
            sheet.setColumnWidth(2, 16 * 256);
            sheet.setColumnWidth(3, 18 * 256);
            sheet.setColumnWidth(4, 10 * 256);
            sheet.setColumnWidth(5, 18 * 256);
            sheet.setColumnWidth(6, 14 * 256);
            sheet.setColumnWidth(7, 65 * 256);

            workbook.write(out);
            return out.toByteArray();
        }
    }

    @Override
    @Transactional
    public CarguePago eliminarLogico(Long carguePagoId) {
        CarguePago carguePago = carguePagoRepository.findById(carguePagoId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el cargue TB/CP con ID: " + carguePagoId));
        carguePago.setDeletedAt(LocalDate.now());
        return carguePagoRepository.save(carguePago);
    }

    private void setMetaPair(Row row, int colStart, String label, String val, CellStyle labelStyle, CellStyle valStyle) {
        Cell cLabel = row.createCell(colStart);
        cLabel.setCellValue(label);
        cLabel.setCellStyle(labelStyle);

        Cell cVal = row.createCell(colStart + 1);
        cVal.setCellValue(val != null ? val : "");
        cVal.setCellStyle(valStyle);
    }

    private void createStyledCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private String nullSafe(String s) {
        return s != null ? s : "";
    }

    private CellStyle crearEstiloTitulo(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 13);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        return style;
    }

    private CellStyle crearEstiloMetaLabel(Workbook wb) {
        CellStyle style = crearEstiloBorde(wb, IndexedColors.GREY_25_PERCENT.getIndex(), true, IndexedColors.BLACK.getIndex());
        return style;
    }

    private CellStyle crearEstiloEncabezado(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        aplicarBordes(style);

        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        return style;
    }

    private CellStyle crearEstiloBorde(Workbook wb, short bgColor, boolean bold, short fontColor) {
        CellStyle style = wb.createCellStyle();
        if (bgColor != IndexedColors.WHITE.getIndex()) {
            style.setFillForegroundColor(bgColor);
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        aplicarBordes(style);

        Font font = wb.createFont();
        font.setBold(bold);
        font.setColor(fontColor);
        style.setFont(font);
        return style;
    }

    private void aplicarBordes(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
