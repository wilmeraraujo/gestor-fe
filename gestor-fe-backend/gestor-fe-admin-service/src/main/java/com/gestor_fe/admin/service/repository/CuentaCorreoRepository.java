package com.gestor_fe.admin.service.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.gestor_fe.admin.service.model.entity.CuentaCorreo;

@Repository
public interface CuentaCorreoRepository extends JpaRepository<CuentaCorreo, Long> {

	Page<CuentaCorreo> findByDeletedAtIsNull(Pageable pageable);

	List<CuentaCorreo> findByDeletedAtIsNull();

	@Query("select x from CuentaCorreo x where deletedAt is null and (upper(x.descripcion) like upper(concat('%', ?1, '%')) or upper(x.codigo) like upper(concat('%', ?1, '%')) or upper(x.nit) like upper(concat('%', ?1, '%')) or upper(x.correo) like upper(concat('%', ?1, '%')))")
	List<CuentaCorreo> findByDescripcion(String desc);

}
