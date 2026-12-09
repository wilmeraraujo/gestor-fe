package com.gestor_fe.admin.service.services.impl;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gestor_fe.admin.service.dto.CuentaCorreoInternaDto;
import com.gestor_fe.admin.service.dto.EstadoSincronizacionDto;
import com.gestor_fe.admin.service.model.entity.CuentaCorreo;
import com.gestor_fe.admin.service.repository.CuentaCorreoRepository;
import com.gestor_fe.admin.service.services.CryptoService;
import com.gestor_fe.admin.service.services.CuentaCorreoService;
import com.service.common.service.GlobalServiceImpl;

import jakarta.mail.Folder;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;

@Service
public class CuentaCorreoServiceImpl extends GlobalServiceImpl<CuentaCorreo, CuentaCorreoRepository>
		implements CuentaCorreoService {

	private final CryptoService cryptoService;

	public CuentaCorreoServiceImpl(CryptoService cryptoService) {
		this.cryptoService = cryptoService;
	}

	@Override
	@Transactional(readOnly = true)
	public Page<CuentaCorreo> findByDeletedAtIsNull(Pageable pageable) {
		return repository.findByDeletedAtIsNull(pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public List<CuentaCorreo> findByDescripcion(String desc) {
		return repository.findByDescripcion(desc);
	}

	@Override
	public CuentaCorreo save(CuentaCorreo entity) {
		prepararCredencialesYValoresPorDefecto(entity);
		return super.save(entity);
	}

	@Override
	@Transactional
	public CuentaCorreo saveWithLog(CuentaCorreo entity, String accion, String observacion, String username) {
		prepararCredencialesYValoresPorDefecto(entity);
		return super.saveWithLog(entity, accion, observacion, username);
	}

	private void prepararCredencialesYValoresPorDefecto(CuentaCorreo entity) {
		if (entity.getNit() != null) {
			entity.setNit(entity.getNit().trim());
		}
		if (entity.getCorreo() != null) {
			entity.setCorreo(entity.getCorreo().trim().toLowerCase());
		}
		if (entity.getCodigo() != null) {
			entity.setCodigo(entity.getCodigo().trim());
		}
		if (entity.getDescripcion() != null) {
			entity.setDescripcion(entity.getDescripcion().trim());
		}

		String proveedor = entity.getProveedor() != null && !entity.getProveedor().isBlank()
				? entity.getProveedor().trim().toUpperCase()
				: "GMAIL";
		entity.setProveedor(proveedor);

		if ("GMAIL".equals(proveedor)) {
			if (entity.getHostImap() == null || entity.getHostImap().isBlank()) {
				entity.setHostImap("imap.gmail.com");
			}
			if (entity.getPuertoImap() == null || entity.getPuertoImap() <= 0) {
				entity.setPuertoImap(993);
			}
			if (entity.getHostSmtp() == null || entity.getHostSmtp().isBlank()) {
				entity.setHostSmtp("smtp.gmail.com");
			}
			if (entity.getPuertoSmtp() == null || entity.getPuertoSmtp() <= 0) {
				entity.setPuertoSmtp(587);
			}
			if (entity.getUsarSsl() == null) {
				entity.setUsarSsl(true);
			}
		} else {
			if (entity.getHostImap() == null || entity.getHostImap().isBlank()) {
				throw new IllegalArgumentException("El servidor IMAP es obligatorio.");
			}
			if (entity.getPuertoImap() == null || entity.getPuertoImap() <= 0) {
				entity.setPuertoImap(993);
			}
			if (entity.getHostSmtp() == null || entity.getHostSmtp().isBlank()) {
				entity.setHostSmtp(entity.getHostImap().replaceFirst("^imap\\.", "smtp."));
			}
			if (entity.getPuertoSmtp() == null || entity.getPuertoSmtp() <= 0) {
				entity.setPuertoSmtp(587);
			}
			if (entity.getUsarSsl() == null) {
				entity.setUsarSsl(true);
			}
		}

		if (entity.getUsuarioCorreo() == null || entity.getUsuarioCorreo().isBlank()) {
			entity.setUsuarioCorreo(entity.getCorreo());
		} else {
			entity.setUsuarioCorreo(entity.getUsuarioCorreo().trim());
		}

		if (entity.getCarpetaEntrada() == null || entity.getCarpetaEntrada().isBlank()) {
			entity.setCarpetaEntrada("INBOX");
		} else {
			entity.setCarpetaEntrada(entity.getCarpetaEntrada().trim());
		}

		if (entity.getSoloNoLeidos() == null) {
			entity.setSoloNoLeidos(true);
		}
		if (entity.getResponderErrores() == null) {
			entity.setResponderErrores(true);
		}
		if (entity.getFrecuenciaMinutos() == null || entity.getFrecuenciaMinutos() < 1) {
			entity.setFrecuenciaMinutos(5);
		}

		if (entity.getPassword() != null && !entity.getPassword().isBlank()) {
			String pwd = "GMAIL".equals(proveedor)
					? entity.getPassword().replaceAll("\\s+", "")
					: entity.getPassword().trim();
			entity.setPasswordCifrada(cryptoService.encriptar(pwd));
		} else if (entity.getId() == null && (entity.getPasswordCifrada() == null || entity.getPasswordCifrada().isBlank())) {
			throw new IllegalArgumentException("La contraseña o App Password del buzón es obligatoria.");
		}
	}

	@Override
	@Transactional
	public Map<String, Object> probarConexion(Long id) {
		CuentaCorreo cuenta = repository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("No se encontró el buzón con ID: " + id));

		Map<String, Object> respuesta = new HashMap<>();
		String passwordPlano = cryptoService.desencriptar(cuenta.getPasswordCifrada());
		if (passwordPlano == null || passwordPlano.isBlank()) {
			respuesta.put("ok", false);
			respuesta.put("mensaje", "El buzón no tiene contraseña configurada.");
			return respuesta;
		}

		String protocoloImap = Boolean.TRUE.equals(cuenta.getUsarSsl()) ? "imaps" : "imap";
		Properties props = new Properties();
		props.put("mail.store.protocol", protocoloImap);
		props.put("mail." + protocoloImap + ".host", cuenta.getHostImap());
		props.put("mail." + protocoloImap + ".port", String.valueOf(cuenta.getPuertoImap()));
		props.put("mail." + protocoloImap + ".ssl.enable", String.valueOf(Boolean.TRUE.equals(cuenta.getUsarSsl())));
		props.put("mail." + protocoloImap + ".connectiontimeout", "12000");
		props.put("mail." + protocoloImap + ".timeout", "15000");

		props.put("mail.smtp.auth", "true");
		props.put("mail.smtp.host", cuenta.getHostSmtp());
		props.put("mail.smtp.port", String.valueOf(cuenta.getPuertoSmtp()));
		if (cuenta.getPuertoSmtp() != null && cuenta.getPuertoSmtp() == 465) {
			props.put("mail.smtp.ssl.enable", "true");
		} else {
			props.put("mail.smtp.starttls.enable", "true");
		}
		props.put("mail.smtp.connectiontimeout", "12000");
		props.put("mail.smtp.timeout", "15000");

		Session session = Session.getInstance(props);
		String carpeta = cuenta.getCarpetaEntrada() != null && !cuenta.getCarpetaEntrada().isBlank()
				? cuenta.getCarpetaEntrada()
				: "INBOX";

		try (Store store = session.getStore(protocoloImap)) {
			store.connect(cuenta.getHostImap(), cuenta.getPuertoImap(), cuenta.getUsuarioCorreo(), passwordPlano);
			Folder folder = store.getFolder(carpeta);
			if (!folder.exists()) {
				throw new IllegalArgumentException("La carpeta IMAP '" + carpeta + "' no existe en el buzón.");
			}
			folder.open(Folder.READ_ONLY);
			int totalMensajes = folder.getMessageCount();
			int noLeidos = folder.getUnreadMessageCount();
			folder.close(false);

			try (Transport transport = session.getTransport("smtp")) {
				transport.connect(cuenta.getHostSmtp(), cuenta.getPuertoSmtp(), cuenta.getUsuarioCorreo(), passwordPlano);
			}

			String msgOk = String.format(
					"Conexión IMAPS y SMTP exitosa con %s. Carpeta '%s': %d mensajes (%d no leídos).",
					cuenta.getCorreo(), carpeta, totalMensajes, noLeidos);

			cuenta.setUltimaEjecucion(LocalDateTime.now());
			cuenta.setUltimoEstado("OK");
			cuenta.setUltimoMensaje(msgOk);
			repository.save(cuenta);

			respuesta.put("ok", true);
			respuesta.put("mensaje", msgOk);
			respuesta.put("totalMensajes", totalMensajes);
			respuesta.put("noLeidos", noLeidos);
			return respuesta;
		} catch (Exception e) {
			String detalle = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
			String msgErr = "Error de conexión con " + cuenta.getCorreo() + ": " + detalle;

			cuenta.setUltimaEjecucion(LocalDateTime.now());
			cuenta.setUltimoEstado("ERROR");
			cuenta.setUltimoMensaje(msgErr.length() > 950 ? msgErr.substring(0, 950) : msgErr);
			repository.save(cuenta);

			respuesta.put("ok", false);
			respuesta.put("mensaje", msgErr);
			return respuesta;
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<CuentaCorreoInternaDto> listarActivasInternas() {
		return repository.findByDeletedAtIsNull().stream()
				.map(this::toInternaDto)
				.collect(Collectors.toList());
	}

	@Override
	@Transactional(readOnly = true)
	public CuentaCorreoInternaDto obtenerInternaPorId(Long id) {
		CuentaCorreo cuenta = repository.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("No se encontró el buzón con ID: " + id));
		return toInternaDto(cuenta);
	}

	@Override
	@Transactional
	public void actualizarEstadoSincronizacion(Long id, EstadoSincronizacionDto dto) {
		repository.findById(id).ifPresent(cuenta -> {
			cuenta.setUltimaEjecucion(dto.getUltimaEjecucion() != null ? dto.getUltimaEjecucion() : LocalDateTime.now());
			cuenta.setUltimoEstado(dto.getUltimoEstado());
			if (dto.getUltimoMensaje() != null) {
				String m = dto.getUltimoMensaje();
				cuenta.setUltimoMensaje(m.length() > 950 ? m.substring(0, 950) : m);
			}
			repository.save(cuenta);
		});
	}

	private CuentaCorreoInternaDto toInternaDto(CuentaCorreo c) {
		CuentaCorreoInternaDto dto = new CuentaCorreoInternaDto();
		dto.setId(c.getId());
		dto.setCodigo(c.getCodigo());
		dto.setDescripcion(c.getDescripcion());
		dto.setNit(c.getNit());
		dto.setCorreo(c.getCorreo());
		dto.setProveedor(c.getProveedor());
		dto.setHostImap(c.getHostImap());
		dto.setPuertoImap(c.getPuertoImap());
		dto.setUsarSsl(c.getUsarSsl());
		dto.setHostSmtp(c.getHostSmtp());
		dto.setPuertoSmtp(c.getPuertoSmtp());
		dto.setUsuarioCorreo(c.getUsuarioCorreo());
		dto.setPasswordPlano(cryptoService.desencriptar(c.getPasswordCifrada()));
		dto.setCarpetaEntrada(c.getCarpetaEntrada());
		dto.setCarpetaProcesados(c.getCarpetaProcesados());
		dto.setCarpetaError(c.getCarpetaError());
		dto.setFiltroAsunto(c.getFiltroAsunto());
		dto.setFiltroRemitente(c.getFiltroRemitente());
		dto.setSoloNoLeidos(c.getSoloNoLeidos());
		dto.setResponderErrores(c.getResponderErrores());
		dto.setCodigoMovimiento(c.getCodigoMovimiento());
		dto.setFechaInicioLectura(c.getFechaInicioLectura());
		dto.setFrecuenciaMinutos(c.getFrecuenciaMinutos());
		dto.setUltimaEjecucion(c.getUltimaEjecucion());
		return dto;
	}

}
