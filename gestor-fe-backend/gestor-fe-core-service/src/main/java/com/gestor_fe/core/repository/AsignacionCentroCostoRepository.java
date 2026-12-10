package com.gestor_fe.core.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.gestor_fe.core.entity.AsignacionCentroCosto;

@Repository
public interface AsignacionCentroCostoRepository extends JpaRepository<AsignacionCentroCosto, Long> {

    List<AsignacionCentroCosto> findByFacturaIdAndDeletedAtIsNullOrderByIdAsc(Long facturaId);

    boolean existsByFacturaIdAndDeletedAtIsNull(Long facturaId);

}
