package com.gestor_fe.admin.service.services;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.gestor_fe.admin.service.model.entity.CentroCosto;
import com.service.common.service.GlobalService;

public interface CentroCostoService extends GlobalService<CentroCosto> {

	Page<CentroCosto> findByDeletedAtIsNull(Pageable pageable);

	List<CentroCosto> findAllActivos();

	List<CentroCosto> findActivosByNit(String nit);

	List<CentroCosto> findByDescripcion(String desc);

}
