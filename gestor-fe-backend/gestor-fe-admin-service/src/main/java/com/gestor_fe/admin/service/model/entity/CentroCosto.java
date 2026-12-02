package com.gestor_fe.admin.service.model.entity;

import com.service.common.entity.Global;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@Table(name = "centro_costo", schema = "admin")
public class CentroCosto extends Global {

	@Column(name = "nit", nullable = false, length = 20)
	private String nit;

}
