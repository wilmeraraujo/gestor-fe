package com.gestor_fe.core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.gestor_fe.core.entity.Gestion;

@Repository
public interface GestionRepository extends JpaRepository<Gestion, Long> {
}
