package com.tramites.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

/** Secret the citizen uses to follow a case. The database only keeps its hash. */
final class CodigoSeguimiento {

	// No 0/O or 1/I: people copy the code by hand.
	private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final SecureRandom AZAR = new SecureRandom();

	private CodigoSeguimiento() {
	}

	/** 20 characters from 32 symbols: 100 random bits. */
	static String nuevo() {
		StringBuilder codigo = new StringBuilder();
		for (int i = 0; i < 20; i++) {
			if (i > 0 && i % 5 == 0) {
				codigo.append('-');
			}
			codigo.append(LETRAS.charAt(AZAR.nextInt(LETRAS.length())));
		}
		return codigo.toString();
	}

	static String hash(String codigo) {
		String limpio = codigo.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
		try {
			return HexFormat.of().formatHex(
					MessageDigest.getInstance("SHA-256").digest(limpio.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
