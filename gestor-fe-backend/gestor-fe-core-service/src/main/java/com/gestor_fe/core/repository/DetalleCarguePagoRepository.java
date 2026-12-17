package com.gestor_fe.core.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.gestor_fe.core.entity.DetalleCarguePago;

@Repository
public interface DetalleCarguePagoRepository extends JpaRepository<DetalleCarguePago, Long> {

    List<DetalleCarguePago> findByCarguePagoIdOrderByIdAsc(Long carguePagoId);

    long countByCarguePagoIdAndEstado(Long carguePagoId, String estado);
}
