package com.tramites.api;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "tramites")
public class Tramite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	String codigoHash;
	@Enumerated(EnumType.STRING)
	Tipo tipo;
	String nombre;
	@Convert(converter = CedulaCifrada.class)
	String cedula;
	String descripcion;
	@Enumerated(EnumType.STRING)
	Estado estado;
	Instant creado;
	@Version
	int version;

	@OneToMany(cascade = CascadeType.PERSIST)
	@JoinColumn(name = "tramite_id", nullable = false, updatable = false)
	@OrderBy("id")
	List<Cambio> historial = new ArrayList<>();

	protected Tramite() {
	}

	Tramite(String codigoHash, Tipo tipo, String nombre, String cedula, String descripcion) {
		this.codigoHash = codigoHash;
		this.tipo = tipo;
		this.nombre = nombre;
		this.cedula = cedula;
		this.descripcion = descripcion;
		this.creado = Instant.now();
		registrar(Estado.RECIBIDO, null, "ciudadano", null);
	}

	void registrar(Estado nuevo, String nota, String autor, String autorId) {
		estado = nuevo;
		historial.add(new Cambio(nuevo, nota, autor, autorId));
	}
}
