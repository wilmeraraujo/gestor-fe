package com.gestor_fe.core.step;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemReader;

import com.gestor_fe.core.dto.SoportePagoZipItemDto;

public class CarguePagoItemReader implements ItemReader<SoportePagoZipItemDto> {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarguePagoItemReader.class);

    private final String rutaZip;
    private Iterator<SoportePagoZipItemDto> iterator;
    private boolean procesado = false;

    public CarguePagoItemReader(String rutaZip) {
        this.rutaZip = rutaZip;
    }

    @Override
    public SoportePagoZipItemDto read() {
        if (!procesado) {
            this.iterator = leerEntradasZip().iterator();
            this.procesado = true;
        }
        if (iterator != null && iterator.hasNext()) {
            return iterator.next();
        }
        return null;
    }

    private List<SoportePagoZipItemDto> leerEntradasZip() {
        List<SoportePagoZipItemDto> items = new ArrayList<>();
        File file = new File(rutaZip);

        if (!file.exists()) {
            LOGGER.error("❌ No se encontró el archivo ZIP de pagos en: {}", rutaZip);
            items.add(new SoportePagoZipItemDto(
                    file.getName(),
                    file.getName(),
                    0L,
                    null,
                    "No se encontró el archivo ZIP en el servidor para su procesamiento."
            ));
            return items;
        }

        try {
            leerConCharset(file, StandardCharsets.UTF_8, items);
        } catch (IllegalArgumentException charsetEx) {
            items.clear();
            try {
                leerConCharset(file, Charset.forName("CP437"), items);
            } catch (Exception ex) {
                LOGGER.error("❌ Error leyendo archivo ZIP de pagos [{}]: {}", rutaZip, ex.getMessage(), ex);
                items.clear();
                items.add(new SoportePagoZipItemDto(
                        file.getName(),
                        file.getName(),
                        file.length(),
                        null,
                        "El archivo ZIP está corrupto o no tiene una codificación válida: " + ex.getMessage()
                ));
            }
        } catch (Exception ex) {
            LOGGER.error("❌ Error leyendo archivo ZIP de pagos [{}]: {}", rutaZip, ex.getMessage(), ex);
            items.clear();
            items.add(new SoportePagoZipItemDto(
                    file.getName(),
                    file.getName(),
                    file.length(),
                    null,
                    "No fue posible descomprimir el archivo ZIP: " + ex.getMessage()
            ));
        }

        return items;
    }

    private void leerConCharset(File file, Charset charset, List<SoportePagoZipItemDto> items) throws IOException {
        try (ZipFile zipFile = new ZipFile(file, charset)) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String rutaInterna = entry.getName();
                if (rutaInterna == null || rutaInterna.startsWith("__MACOSX/")) {
                    continue;
                }
                String baseName = extraerNombreBase(rutaInterna);
                if (baseName.isBlank() || baseName.startsWith("._")) {
                    continue;
                }

                try (InputStream is = zipFile.getInputStream(entry)) {
                    byte[] bytes = is.readAllBytes();
                    long tamano = entry.getSize() > 0 ? entry.getSize() : bytes.length;
                    items.add(new SoportePagoZipItemDto(baseName, rutaInterna, tamano, bytes, null));
                } catch (Exception entryEx) {
                    items.add(new SoportePagoZipItemDto(
                            baseName,
                            rutaInterna,
                            0L,
                            null,
                            "Error al leer la entrada del ZIP: " + entryEx.getMessage()
                    ));
                }
            }
        }
    }

    private String extraerNombreBase(String rutaInterna) {
        String normalizada = rutaInterna.replace("\\", "/");
        int idx = normalizada.lastIndexOf('/');
        return idx >= 0 ? normalizada.substring(idx + 1).trim() : normalizada.trim();
    }
}
