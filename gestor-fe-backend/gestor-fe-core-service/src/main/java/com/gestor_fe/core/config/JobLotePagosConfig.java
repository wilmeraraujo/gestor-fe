package com.gestor_fe.core.config;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import com.gestor_fe.core.client.AdminFeignClient;
import com.gestor_fe.core.dto.CarguePagoResultadoDto;
import com.gestor_fe.core.dto.SoportePagoZipItemDto;
import com.gestor_fe.core.repository.DetalleCarguePagoRepository;
import com.gestor_fe.core.repository.DocumentoRepository;
import com.gestor_fe.core.repository.FacturaRepository;
import com.gestor_fe.core.repository.GestionRepository;
import com.gestor_fe.core.step.CarguePagoItemReader;
import com.gestor_fe.core.step.CarguePagoProcessor;
import com.gestor_fe.core.step.CarguePagoWriter;

@Configuration
public class JobLotePagosConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    @Value("${ruta.storage.validos}")
    private String rutaStorageValidos;

    public JobLotePagosConfig(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean(name = "procesarLotePagosJob")
    public Job procesarLotePagosJob(
            JobLotePagosListener listener,
            @Qualifier("stepCarguePagos") Step stepCarguePagos) {
        return new JobBuilder("procesarLotePagosJob", jobRepository)
                .listener(listener)
                .start(stepCarguePagos)
                .build();
    }

    @Bean(name = "stepCarguePagos")
    public Step stepCarguePagos(
            @Qualifier("carguePagoReader") ItemReader<SoportePagoZipItemDto> reader,
            @Qualifier("carguePagoProcessor") ItemProcessor<SoportePagoZipItemDto, CarguePagoResultadoDto> processor,
            @Qualifier("carguePagoWriter") ItemWriter<CarguePagoResultadoDto> writer) {
        return new StepBuilder("stepCarguePagos", jobRepository)
                .<SoportePagoZipItemDto, CarguePagoResultadoDto>chunk(50, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean(name = "carguePagoReader")
    @StepScope
    public ItemReader<SoportePagoZipItemDto> carguePagoReader(
            @Value("#{jobParameters['fullPathFileName']}") String fullPathFileName) {
        return new CarguePagoItemReader(fullPathFileName);
    }

    @Bean(name = "carguePagoProcessor")
    @StepScope
    public ItemProcessor<SoportePagoZipItemDto, CarguePagoResultadoDto> carguePagoProcessor(
            @Value("#{jobParameters['carguePagoId']}") Long carguePagoId,
            FacturaRepository facturaRepository,
            DocumentoRepository documentoRepository,
            AdminFeignClient adminFeignClient) {
        return new CarguePagoProcessor(carguePagoId, facturaRepository, documentoRepository, adminFeignClient);
    }

    @Bean(name = "carguePagoWriter")
    @StepScope
    public ItemWriter<CarguePagoResultadoDto> carguePagoWriter(
            @Value("#{jobParameters['usuario']}") String usuario,
            FacturaRepository facturaRepository,
            DocumentoRepository documentoRepository,
            GestionRepository gestionRepository,
            DetalleCarguePagoRepository detalleCarguePagoRepository) {
        return new CarguePagoWriter(
                facturaRepository,
                documentoRepository,
                gestionRepository,
                detalleCarguePagoRepository,
                rutaStorageValidos,
                usuario);
    }
}
