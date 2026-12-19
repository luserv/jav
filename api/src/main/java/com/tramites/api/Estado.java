package com.tramites.api;

public enum Estado {
	RECIBIDO, EN_REVISION, APROBADO, RECHAZADO;

	boolean puedePasarA(Estado nuevo, boolean esAdmin) {
		return switch (this) {
			case RECIBIDO -> nuevo == EN_REVISION;
			case EN_REVISION -> nuevo == APROBADO || nuevo == RECHAZADO;
			// Only an admin reopens a decided case.
			case APROBADO, RECHAZADO -> esAdmin && nuevo == EN_REVISION;
		};
	}
}
