package com.gestor_fe.admin.service.services;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CryptoService {

	private static final String ALGORITHM = "AES/GCM/NoPadding";
	private static final int IV_LENGTH = 12;
	private static final int TAG_LENGTH_BIT = 128;

	private final SecretKeySpec keySpec;
	private final SecureRandom secureRandom = new SecureRandom();

	public CryptoService(@Value("${mail.crypto.secret:GestorFeMailSecretKey2026!}") String secret) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] keyBytes = digest.digest(secret.getBytes(StandardCharsets.UTF_8));
			this.keySpec = new SecretKeySpec(keyBytes, "AES");
		} catch (Exception e) {
			throw new IllegalStateException("No se pudo inicializar la llave de cifrado de correo", e);
		}
	}

	public String encriptar(String plainText) {
		if (plainText == null || plainText.isBlank()) {
			return null;
		}
		try {
			byte[] iv = new byte[IV_LENGTH];
			secureRandom.nextBytes(iv);

			Cipher cipher = Cipher.getInstance(ALGORITHM);
			cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
			byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

			ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
			buffer.put(iv);
			buffer.put(cipherText);
			return Base64.getEncoder().encodeToString(buffer.array());
		} catch (Exception e) {
			throw new IllegalStateException("Error cifrando credencial de correo", e);
		}
	}

	public String desencriptar(String encryptedBase64) {
		if (encryptedBase64 == null || encryptedBase64.isBlank()) {
			return null;
		}
		try {
			byte[] decoded = Base64.getDecoder().decode(encryptedBase64);
			ByteBuffer buffer = ByteBuffer.wrap(decoded);

			byte[] iv = new byte[IV_LENGTH];
			buffer.get(iv);

			byte[] cipherText = new byte[buffer.remaining()];
			buffer.get(cipherText);

			Cipher cipher = Cipher.getInstance(ALGORITHM);
			cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
			byte[] plainBytes = cipher.doFinal(cipherText);
			return new String(plainBytes, StandardCharsets.UTF_8);
		} catch (Exception e) {
			throw new IllegalStateException("Error descifrando credencial de correo", e);
		}
	}

}
