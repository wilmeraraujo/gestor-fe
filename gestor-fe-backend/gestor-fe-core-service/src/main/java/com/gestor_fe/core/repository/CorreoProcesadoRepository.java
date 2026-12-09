package com.gestor_fe.core.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.gestor_fe.core.entity.CorreoProcesado;

@Repository
public interface CorreoProcesadoRepository
        extends JpaRepository<CorreoProcesado, Long>, JpaSpecificationExecutor<CorreoProcesado> {

    Optional<CorreoProcesado> findByCuentaCorreoIdAndMessageId(Long cuentaCorreoId, String messageId);

    List<CorreoProcesado> findTop100ByCuentaCorreoIdOrderByFechaProcesoDesc(Long cuentaCorreoId);

}
