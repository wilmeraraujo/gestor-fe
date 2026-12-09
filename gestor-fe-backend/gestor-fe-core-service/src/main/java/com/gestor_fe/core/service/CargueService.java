package com.gestor_fe.core.service;

import java.io.File;
import java.util.List;

import org.springframework.batch.core.JobExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.gestor_fe.core.entity.Cargue;

public interface CargueService {

    Cargue save(Cargue cargue);

    void runBatchJobAsynchronously(File fileToImport, Cargue cargue);

    void runBatchJobAsynchronously(File fileToImport, Cargue cargue, boolean esAdmin);

    JobExecution runBatchJobSynchronously(File fileToImport, Cargue cargue, boolean esAdmin) throws Exception;

    Page<Cargue> findByDeletedAtIsNull(Pageable pageable);

    Page<Cargue> findCarguesSegunRol(String usuario, List<String> roles, Pageable pageable);

    List<Cargue> findByNitPrestador(String desc);
    
	Cargue eliminarLogico(Long cargueId);
}