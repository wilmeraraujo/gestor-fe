package com.gestor_fe.admin.service.services.impl;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gestor_fe.admin.service.model.entity.CentroCosto;
import com.gestor_fe.admin.service.repository.CentroCostoRepository;
import com.gestor_fe.admin.service.services.CentroCostoService;
import com.service.common.service.GlobalServiceImpl;

@Service
public class CentroCostoServiceImpl extends GlobalServiceImpl<CentroCosto, CentroCostoRepository>
		implements CentroCostoService {

	@Override
	@Transactional(readOnly = true)
	public Page<CentroCosto> findByDeletedAtIsNull(Pageable pageable) {
		return repository.findByDeletedAtIsNull(pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public List<CentroCosto> findAllActivos() {
		return repository.findByDeletedAtIsNullOrderByCodigoAsc();
	}

	@Override
	@Transactional(readOnly = true)
	public List<CentroCosto> findActivosByNit(String nit) {
		return repository.findByNitAndDeletedAtIsNullOrderByCodigoAsc(nit);
	}

	@Override
	@Transactional(readOnly = true)
	public List<CentroCosto> findByDescripcion(String desc) {
		return repository.findByDescripcion(desc);
	}

}
