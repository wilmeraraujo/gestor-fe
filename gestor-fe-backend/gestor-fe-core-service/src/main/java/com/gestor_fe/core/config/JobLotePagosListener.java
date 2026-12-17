package com.gestor_fe.core.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.JobParameters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.gestor_fe.core.entity.CarguePago;
import com.gestor_fe.core.entity.DetalleCarguePago;
import com.gestor_fe.core.repository.CarguePagoRepository;
import com.gestor_fe.core.repository.DetalleCarguePagoRepository;
import com.gestor_fe.core.service.SseNotificationService;

@Component
public class JobLotePagosListener implements JobExecutionListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(JobLotePagosListener.class);

    @Autowired
    private CarguePagoRepository carguePagoRepository;

    @Autowired
    private DetalleCarguePagoRepository detalleCarguePagoRepository;

    @Autowired
    private SseNotificationService sseNotificationService;

    @Override
    public void beforeJob(JobExecution jobExecution) {
        Long carguePagoId = jobExecution.getJobParameters().getLong("carguePagoId");
        LOGGER.info("=== 🚀 [beforeJob TB/CP] Iniciando cargue masivo de soportes pago ID: {} ===", carguePagoId);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        JobParameters parameters = jobExecution.getJobParameters();
        Long carguePagoId = parameters.getLong("carguePagoId");
        String rutaZipOriginal = parameters.getString("fullPathFileName");
        String usuario = parameters.getString("usuario");

        if (rutaZipOriginal != null) {
            try {
                Files.deleteIfExists(Paths.get(rutaZipOriginal));
            } catch (IOException e) {
                LOGGER.error("❌ Error eliminando ZIP temporal de pagos {}: {}", rutaZipOriginal, e.getMessage());
            }
        }

        Optional<CarguePago> opt = carguePagoRepository.findById(carguePagoId);
        if (opt.isEmpty()) {
            return;
        }

        CarguePago carguePago = opt.get();
        carguePago.setJobExecutionId(jobExecution.getId());

        int cargados = (int) detalleCarguePagoRepository.countByCarguePagoIdAndEstado(carguePagoId, "CARGADO");
        int errores = (int) detalleCarguePagoRepository.countByCarguePagoIdAndEstado(carguePagoId, "ERROR");

        if (cargados == 0 && errores == 0) {
            DetalleCarguePago detalleVacio = new DetalleCarguePago();
            detalleVacio.setCarguePagoId(carguePagoId);
            detalleVacio.setNombreArchivo(carguePago.getNombreArchivo());
            detalleVacio.setEstado("ERROR");
            detalleVacio.setMensaje(jobExecution.getStatus() == BatchStatus.COMPLETED
                    ? "El archivo ZIP no contiene archivos válidos para procesar."
                    : "El procesamiento por lotes falló inesperadamente.");
            detalleVacio.setCreatedAt(LocalDateTime.now());
            detalleCarguePagoRepository.save(detalleVacio);
            errores = 1;
        }

        String estadoFinal;
        if (jobExecution.getStatus() != BatchStatus.COMPLETED && cargados == 0) {
            estadoFinal = "ERROR";
        } else if (cargados > 0 && errores == 0) {
            estadoFinal = "EXITO";
        } else if (cargados > 0) {
            estadoFinal = "PARCIAL";
        } else {
            estadoFinal = "ERROR";
        }

        carguePago.setSoportesCargados(cargados);
        carguePago.setCantidadErrores(errores);
        carguePago.setTotalArchivos(cargados + errores);
        carguePago.setEstado(estadoFinal);

        carguePagoRepository.saveAndFlush(carguePago);
        LOGGER.info("🏁 [afterJob TB/CP] ID: {}, Estado: {}, Cargados: {}, Errores: {}",
                carguePagoId, estadoFinal, cargados, errores);

        if (usuario != null && !usuario.isBlank()) {
            sseNotificationService.notificarFinCarguePago(usuario, carguePagoId, estadoFinal, cargados, errores);
        }
    }
}
