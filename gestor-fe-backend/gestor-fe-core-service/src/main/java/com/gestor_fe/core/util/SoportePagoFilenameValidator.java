package com.gestor_fe.core.util;

import java.util.Arrays;

import lombok.AllArgsConstructor;
import lombok.Data;

public final class SoportePagoFilenameValidator {

    private SoportePagoFilenameValidator() {
    }

    @Data
    @AllArgsConstructor
    public static class ParsedSoportePago {
        private final String nit;
        private final String numeroFactura;
        private final String tipo;
        private final String identificador;
    }

    public static ParsedSoportePago parseAndValidate(String nombreArchivo) {
        if (nombreArchivo == null || !nombreArchivo.contains(".")) {
            throw new IllegalArgumentException("El archivo no tiene extensión válida. Se requiere extensión .pdf.");
        }

        int lastDot = nombreArchivo.lastIndexOf('.');
        String ext = nombreArchivo.substring(lastDot + 1).toLowerCase().trim();
        String nombreSinExt = nombreArchivo.substring(0, lastDot).trim();

        if (!"pdf".equals(ext)) {
            throw new IllegalArgumentException(
                    "Formato no permitido (." + ext.toUpperCase() + "). Solo se admiten archivos .PDF.");
        }

        String[] partes = nombreSinExt.split("-");
        if (partes.length < 4) {
            throw new IllegalArgumentException(
                    "Nomenclatura inválida. Debe seguir el formato nit-numerofactura-tipo-identificador.pdf (ej: 814000337-FEMM290-TB-222.pdf).");
        }

        String nit = partes[0].trim();
        String tipo = partes[partes.length - 2].trim().toUpperCase();
        String identificador = partes[partes.length - 1].trim();
        String numeroFactura = String.join("-", Arrays.copyOfRange(partes, 1, partes.length - 2)).trim();

        if (nit.isBlank() || numeroFactura.isBlank() || tipo.isBlank() || identificador.isBlank()) {
            throw new IllegalArgumentException(
                    "Nomenclatura incompleta. Ningún segmento de nit-numerofactura-tipo-identificador puede estar vacío.");
        }

        if (!"TB".equals(tipo) && !"CP".equals(tipo)) {
            throw new IllegalArgumentException(
                    "Tipo de soporte inválido [" + tipo + "]. Solo se permite TB (Transferencia) o CP (Comprobante de Pago).");
        }

        return new ParsedSoportePago(nit, numeroFactura, tipo, identificador);
    }

    public static void validateForFacturaAndTipo(
            String nombreArchivo,
            String expectedNit,
            String expectedNumeroFactura,
            String expectedTipo) {
        ParsedSoportePago parsed = parseAndValidate(nombreArchivo);

        String nitEsperado = expectedNit != null ? expectedNit.trim() : "";
        String numEsperado = expectedNumeroFactura != null ? expectedNumeroFactura.trim() : "";

        if (!parsed.getNit().equals(nitEsperado)) {
            throw new IllegalArgumentException(String.format(
                    "El NIT en el nombre del archivo [%s] no coincide con el NIT de la factura [%s].",
                    parsed.getNit(), nitEsperado));
        }

        if (!parsed.getNumeroFactura().equalsIgnoreCase(numEsperado)) {
            throw new IllegalArgumentException(String.format(
                    "El número de factura en el nombre del archivo [%s] no coincide con la factura [%s].",
                    parsed.getNumeroFactura(), numEsperado));
        }

        if (!parsed.getTipo().equalsIgnoreCase(expectedTipo)) {
            throw new IllegalArgumentException(String.format(
                    "El tipo en el nombre del archivo es [%s], pero este campo requiere soporte [%s].",
                    parsed.getTipo(), expectedTipo));
        }
    }
}
