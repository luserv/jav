package com.tramites.api;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tramites")
public class TramiteController {

	static final int POR_PAGINA = 20;

	record Nuevo(@NotNull Tipo tipo, @NotBlank @Size(max = 150) String nombre, @NotNull String cedula,
			@NotBlank @Size(max = 2000) String descripcion) {

		@AssertTrue(message = "cédula no válida")
		boolean isCedulaValida() {
			return cedula != null && Cedula.esValida(cedula);
		}
	}

	record Creado(String codigo) {
	}

	record Codigo(@NotBlank @Size(max = 40) String codigo) {
	}

	record Avance(Estado estado, String nota, Instant fecha) {
	}

	/** What the holder of the code sees: no personal data and no staff names. */
	record Seguimiento(Tipo tipo, Estado estado, Instant creado, List<Avance> historial) {
	}

	record Resumen(Long id, Tipo tipo, String nombre, Estado estado, Instant creado) {
	}

	record Registro(Estado estado, String nota, String autor, Instant fecha) {
	}

	record Detalle(Long id, Tipo tipo, String nombre, String cedula, String descripcion, Estado estado, Instant creado,
			List<Registro> historial) {
	}

	record NuevoEstado(@NotNull Estado estado, @Size(max = 500) String nota) {
	}

	private final TramiteRepository tramites;

	TramiteController(TramiteRepository tramites) {
		this.tramites = tramites;
	}

	// shortcut: no rate limit on the two public endpoints, add it with the WAF in front of the app.
	@Operation(summary = "Enviar un trámite", description = "Público. Devuelve el código de seguimiento una sola vez.")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Creado crear(@Valid @RequestBody Nuevo datos) {
		String codigo = CodigoSeguimiento.nuevo();
		tramites.save(new Tramite(CodigoSeguimiento.hash(codigo), datos.tipo(), datos.nombre().strip(), datos.cedula(),
				datos.descripcion().strip()));
		return new Creado(codigo);
	}

	// POST, so that the code never ends up in a URL or an access log.
	@Operation(summary = "Consultar un trámite con su código", description = "Público.")
	@PostMapping("/consulta")
	@Transactional(readOnly = true)
	public Seguimiento consultar(@Valid @RequestBody Codigo datos) {
		Tramite t = tramites.findByCodigoHash(CodigoSeguimiento.hash(datos.codigo())).orElseThrow(this::noExiste);
		return new Seguimiento(t.tipo, t.estado, t.creado,
				t.historial.stream().map(c -> new Avance(c.estado, c.nota, c.fecha)).toList());
	}

	@Operation(summary = "Listar trámites", description = "Funcionarios. Del más reciente al más antiguo, 20 por página.")
	@GetMapping
	List<Resumen> listar(@RequestParam(required = false) Estado estado,
			@RequestParam(defaultValue = "0") @PositiveOrZero int pagina) {
		Pageable orden = PageRequest.of(pagina, POR_PAGINA, Sort.by("id").descending());
		List<Tramite> lista = estado == null ? tramites.findAll(orden).getContent()
				: tramites.findByEstado(estado, orden);
		return lista.stream().map(t -> new Resumen(t.id, t.tipo, t.nombre, t.estado, t.creado)).toList();
	}

	@Operation(summary = "Ver un trámite", description = "Funcionarios.")
	@GetMapping("/{id}")
	@Transactional(readOnly = true)
	public Detalle ver(@PathVariable Long id) {
		return detalle(tramites.findById(id).orElseThrow(this::noExiste));
	}

	@Operation(summary = "Cambiar el estado",
			description = "Funcionarios. Un rechazo exige nota. Solo un administrador reabre un trámite decidido.")
	@PostMapping("/{id}/estado")
	@Transactional
	public Detalle cambiarEstado(@PathVariable Long id, @Valid @RequestBody NuevoEstado cambio,
			JwtAuthenticationToken usuario) {
		Tramite t = tramites.findById(id).orElseThrow(this::noExiste);
		String nota = cambio.nota() == null || cambio.nota().isBlank() ? null : cambio.nota().strip();
		if (cambio.estado() == Estado.RECHAZADO && nota == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		if (!t.estado.puedePasarA(cambio.estado(), esAdmin(usuario))) {
			throw new ResponseStatusException(HttpStatus.CONFLICT);
		}
		String oid = usuario.getToken().getClaimAsString("oid");
		String nombre = usuario.getToken().getClaimAsString("name");
		t.registrar(cambio.estado(), nota, nombre == null ? oid : nombre, oid);
		tramites.flush();
		return detalle(t);
	}

	/** Two officers changed the same case at once: the second one has to look again. */
	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	void cambioSimultaneo() {
	}

	private static Detalle detalle(Tramite t) {
		return new Detalle(t.id, t.tipo, t.nombre, t.cedula, t.descripcion, t.estado, t.creado,
				t.historial.stream().map(c -> new Registro(c.estado, c.nota, c.autor, c.fecha)).toList());
	}

	private static boolean esAdmin(Authentication usuario) {
		return usuario.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
	}

	private ResponseStatusException noExiste() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND);
	}
}
