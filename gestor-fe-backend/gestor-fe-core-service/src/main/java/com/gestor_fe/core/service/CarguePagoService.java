package com.gestor_fe.core.service;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.gestor_fe.core.entity.CarguePago;
import com.gestor_fe.core.entity.DetalleCarguePago;

public interface CarguePagoService {

    CarguePago save(CarguePago carguePago);

    void runBatchJobAsynchronously(File fileToImport, CarguePago carguePago);

    Page<CarguePago> findCarguesSegunRol(String usuario, List<String> roles, Pageable pageable);

    List<CarguePago> buscarActivosPorTexto(String texto);

    List<DetalleCarguePago> obtenerDetalle(Long carguePagoId);

    byte[] generarExcelResumen(Long carguePagoId) throws IOException;

    CarguePago eliminarLogico(Long carguePagoId);
}
