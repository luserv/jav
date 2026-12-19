package com.tramites.api;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/** One entry of the case history. Never updated. */
@Entity
@Immutable
@Table(name = "cambios")
public class Cambio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	@Enumerated(EnumType.STRING)
	Estado estado;
	String nota;
	String autor;
	/** Entra ID object id: unlike the name, it never changes. */
	String autorId;
	Instant fecha;

	protected Cambio() {
	}

	Cambio(Estado estado, String nota, String autor, String autorId) {
		this.estado = estado;
		this.nota = nota;
		this.autor = autor;
		this.autorId = autorId;
		this.fecha = Instant.now();
	}
}
