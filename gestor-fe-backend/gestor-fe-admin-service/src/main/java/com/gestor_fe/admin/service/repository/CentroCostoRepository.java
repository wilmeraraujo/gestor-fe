package com.gestor_fe.admin.service.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.gestor_fe.admin.service.model.entity.CentroCosto;

@Repository
public interface CentroCostoRepository extends JpaRepository<CentroCosto, Long> {

	Page<CentroCosto> findByDeletedAtIsNull(Pageable pageable);

	List<CentroCosto> findByDeletedAtIsNullOrderByCodigoAsc();

	List<CentroCosto> findByNitAndDeletedAtIsNullOrderByCodigoAsc(String nit);

	@Query("select x from CentroCosto x where deletedAt is null and (upper(x.descripcion) like upper(concat('%', ?1, '%')) or upper(x.codigo) like upper(concat('%', ?1, '%')) or upper(x.nit) like upper(concat('%', ?1, '%')))")
	List<CentroCosto> findByDescripcion(String desc);

}
