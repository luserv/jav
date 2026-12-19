package com.tramites.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
		// H2 has no datetimeoffset type.
		"DB_URL=jdbc:h2:mem:test;MODE=MSSQLServer;INIT=CREATE DOMAIN IF NOT EXISTS DATETIMEOFFSET AS TIMESTAMP(7) WITH TIME ZONE",
		"JWT_ISSUER=https://issuer.invalid/t/v2.0",
		"JWT_AUDIENCE=test",
		"CEDULA_KEY=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=" })
@AutoConfigureMockMvc
class TramiteControllerTest {

	private static final String CEDULA = "1710034065";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate db;

	private static JwtRequestPostProcessor con(String rol) {
		return jwt().jwt(t -> t.claim("oid", "oid-1").claim("name", "Rosa Vera"))
			.authorities(new SimpleGrantedAuthority("ROLE_" + rol));
	}

	private ResultActions enviar(String cedula) throws Exception {
		return mvc.perform(post("/api/tramites").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"tipo":"PERMISO","nombre":"Ana Ñandú","cedula":"%s","descripcion":"Permiso de construcción"}"""
				.formatted(cedula)));
	}

	private String nuevoCodigo() throws Exception {
		return JsonPath.read(enviar(CEDULA).andExpect(status().isCreated()).andReturn().getResponse()
			.getContentAsString(), "$.codigo");
	}

	private ResultActions consultar(String codigo) throws Exception {
		return mvc.perform(post("/api/tramites/consulta").contentType(MediaType.APPLICATION_JSON)
			.content("{\"codigo\":\"%s\"}".formatted(codigo)));
	}

	private long ultimoId() {
		return db.queryForObject("select max(id) from tramites", Long.class);
	}

	private ResultActions mover(long id, String estado, String nota, String rol) throws Exception {
		return mvc.perform(post("/api/tramites/{id}/estado", id).with(con(rol)).contentType(MediaType.APPLICATION_JSON)
			.content("{\"estado\":\"%s\",\"nota\":\"%s\"}".formatted(estado, nota)));
	}

	@Test
	void recorridoCompleto() throws Exception {
		String codigo = nuevoCodigo();
		long id = ultimoId();

		mover(id, "EN_REVISION", "", "FUNCIONARIO").andExpect(status().isOk());
		mover(id, "RECHAZADO", " ", "FUNCIONARIO").andExpect(status().isBadRequest());
		mover(id, "RECHAZADO", "Falta el plano", "FUNCIONARIO").andExpect(status().isOk())
			.andExpect(jsonPath("$.cedula").value(CEDULA))
			.andExpect(jsonPath("$.historial", hasSize(3)))
			.andExpect(jsonPath("$.historial[2].autor").value("Rosa Vera"));
		mover(id, "EN_REVISION", "", "FUNCIONARIO").andExpect(status().isConflict());
		mover(id, "EN_REVISION", "", "ADMIN").andExpect(status().isOk());

		// The citizen may type the code in lower case and without dashes.
		consultar(codigo.toLowerCase().replace("-", "")).andExpect(status().isOk())
			.andExpect(jsonPath("$.estado").value("EN_REVISION"))
			.andExpect(jsonPath("$.historial[2].nota").value("Falta el plano"))
			.andExpect(content().string(not(containsString("Rosa"))))
			.andExpect(content().string(not(containsString(CEDULA))));
	}

	@Test
	void noSePuedeSaltarLaRevision() throws Exception {
		nuevoCodigo();
		mover(ultimoId(), "APROBADO", "", "ADMIN").andExpect(status().isConflict());
	}

	@Test
	void guardaCedulaCifradaYSoloElHashDelCodigo() throws Exception {
		String codigo = nuevoCodigo();
		byte[] cedula = db.queryForObject("select cedula from tramites where id = ?", byte[].class, ultimoId());
		assertThat(new String(cedula, StandardCharsets.ISO_8859_1)).doesNotContain(CEDULA);
		assertThat(db.queryForObject("select codigo_hash from tramites where id = ?", String.class, ultimoId()))
			.isEqualTo(CodigoSeguimiento.hash(codigo)).doesNotContain(codigo);
	}

	@Test
	void soloFuncionariosVenLaLista() throws Exception {
		nuevoCodigo();
		mvc.perform(get("/api/tramites")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/tramites").with(con("OTRO"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/tramites/{id}", ultimoId())).andExpect(status().isUnauthorized());
		mvc.perform(get("/actuator/env").with(con("ADMIN"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/tramites?estado=RECIBIDO").with(con("FUNCIONARIO"))).andExpect(status().isOk())
			.andExpect(jsonPath("$[0].estado").value("RECIBIDO"))
			.andExpect(jsonPath("$[0].cedula").doesNotExist());
		mvc.perform(get("/api/tramites?pagina=-1").with(con("FUNCIONARIO"))).andExpect(status().isBadRequest());
	}

	@Test
	void rechazaDatosInvalidos() throws Exception {
		enviar("1710034066").andExpect(status().isBadRequest());
		enviar("9910034065").andExpect(status().isBadRequest());
		enviar("abc").andExpect(status().isBadRequest());
		consultar("AAAAA-AAAAA-AAAAA-AAAAA").andExpect(status().isNotFound());
	}

	@Test
	void publicaConfigYSwagger() throws Exception {
		mvc.perform(get("/api/config")).andExpect(jsonPath("$.authority").value("https://issuer.invalid/t"));
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
	}
}
