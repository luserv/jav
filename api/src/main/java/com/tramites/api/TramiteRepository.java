package com.tramites.api;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TramiteRepository extends JpaRepository<Tramite, Long> {

	Optional<Tramite> findByCodigoHash(String codigoHash);

	List<Tramite> findByEstado(Estado estado, Pageable pagina);
}
