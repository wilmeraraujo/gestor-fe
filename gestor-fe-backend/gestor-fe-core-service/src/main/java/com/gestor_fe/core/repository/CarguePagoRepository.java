package com.gestor_fe.core.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.gestor_fe.core.entity.CarguePago;

@Repository
public interface CarguePagoRepository extends JpaRepository<CarguePago, Long> {

    Page<CarguePago> findByDeletedAtIsNull(Pageable pageable);

    Page<CarguePago> findByUsuarioIgnoreCaseAndDeletedAtIsNull(String usuario, Pageable pageable);

    @Query("SELECT c FROM CarguePago c WHERE c.deletedAt IS NULL AND ("
         + "LOWER(c.nombreArchivo) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
         + "LOWER(c.estado) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
         + "LOWER(c.usuario) LIKE LOWER(CONCAT('%', :texto, '%'))) "
         + "ORDER BY c.id DESC")
    List<CarguePago> buscarActivosPorTexto(@Param("texto") String texto);
}
