package com.tramites.api;

/** Ecuadorian national ID: province, person digit and modulo 10 check digit. */
final class Cedula {

	private Cedula() {
	}

	static boolean esValida(String cedula) {
		if (!cedula.matches("[0-9]{10}")) {
			return false;
		}
		int provincia = Integer.parseInt(cedula.substring(0, 2));
		if ((provincia < 1 || provincia > 24) && provincia != 30 || cedula.charAt(2) > '5') {
			return false;
		}
		int suma = 0;
		for (int i = 0; i < 9; i++) {
			int n = (cedula.charAt(i) - '0') * (i % 2 == 0 ? 2 : 1);
			suma += n > 9 ? n - 9 : n;
		}
		return (10 - suma % 10) % 10 == cedula.charAt(9) - '0';
	}
}
