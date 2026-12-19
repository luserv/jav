package com.tramites.api;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.spec.SecretKeySpec;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.AesBytesEncryptor;
import org.springframework.security.crypto.encrypt.AesBytesEncryptor.CipherAlgorithm;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.stereotype.Component;

@Component
@Converter
public class CedulaCifrada implements AttributeConverter<String, byte[]> {

	private final AesBytesEncryptor cifrador;

	public CedulaCifrada(@Value("${CEDULA_KEY}") String claveBase64) {
		// An unresolved Key Vault reference starts with "@", so decoding fails and the app does not start.
		byte[] clave = Base64.getDecoder().decode(claveBase64);
		if (clave.length != 32) {
			throw new IllegalArgumentException("CEDULA_KEY must be 32 bytes in base64");
		}
		cifrador = new AesBytesEncryptor(new SecretKeySpec(clave, "AES"), KeyGenerators.secureRandom(16),
				CipherAlgorithm.GCM);
	}

	@Override
	public byte[] convertToDatabaseColumn(String cedula) {
		return cifrador.encrypt(cedula.getBytes(StandardCharsets.UTF_8));
	}

	@Override
	public String convertToEntityAttribute(byte[] cifrada) {
		return new String(cifrador.decrypt(cifrada), StandardCharsets.UTF_8);
	}
}
