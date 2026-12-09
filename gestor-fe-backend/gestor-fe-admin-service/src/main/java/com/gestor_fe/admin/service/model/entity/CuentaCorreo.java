package com.gestor_fe.admin.service.model.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonProperty.Access;
import com.service.common.entity.Global;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@Table(name = "cuenta_correo", schema = "admin")
public class CuentaCorreo extends Global {

	@Column(name = "nit", nullable = false, length = 20)
	private String nit;

	@Column(name = "correo", nullable = false, length = 150)
	private String correo;

	@Column(name = "proveedor", nullable = false, length = 30)
	private String proveedor = "GMAIL";

	@Column(name = "host_imap", nullable = false, length = 120)
	private String hostImap = "imap.gmail.com";

	@Column(name = "puerto_imap", nullable = false)
	private Integer puertoImap = 993;

	@Column(name = "usar_ssl", nullable = false)
	private Boolean usarSsl = true;

	@Column(name = "host_smtp", nullable = false, length = 120)
	private String hostSmtp = "smtp.gmail.com";

	@Column(name = "puerto_smtp", nullable = false)
	private Integer puertoSmtp = 587;

	@Column(name = "usuario_correo", nullable = false, length = 150)
	private String usuarioCorreo;

	@JsonIgnore
	@Column(name = "password_cifrada", length = 500)
	private String passwordCifrada;

	@Transient
	@JsonProperty(access = Access.WRITE_ONLY)
	private String password;

	@Column(name = "carpeta_entrada", length = 100)
	private String carpetaEntrada = "INBOX";

	@Column(name = "carpeta_procesados", length = 100)
	private String carpetaProcesados;

	@Column(name = "carpeta_error", length = 100)
	private String carpetaError;

	@Column(name = "filtro_asunto", length = 200)
	private String filtroAsunto;

	@Column(name = "filtro_remitente", length = 200)
	private String filtroRemitente;

	@Column(name = "solo_no_leidos", nullable = false)
	private Boolean soloNoLeidos = true;

	@Column(name = "responder_errores", nullable = false)
	private Boolean responderErrores = true;

	@Column(name = "codigo_movimiento", length = 50)
	private String codigoMovimiento;

	@Column(name = "fecha_inicio_lectura")
	private LocalDate fechaInicioLectura;

	@Column(name = "frecuencia_minutos", nullable = false)
	private Integer frecuenciaMinutos = 5;

	@Column(name = "ultima_ejecucion")
	private LocalDateTime ultimaEjecucion;

	@Column(name = "ultimo_estado", length = 30)
	private String ultimoEstado;

	@Column(name = "ultimo_mensaje", length = 1000)
	private String ultimoMensaje;

	public boolean isTienePassword() {
		return passwordCifrada != null && !passwordCifrada.isBlank();
	}

}
