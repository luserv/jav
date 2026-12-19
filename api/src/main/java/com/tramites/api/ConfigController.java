package com.tramites.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public values: what the browser needs to start the Entra ID login, and the running version. */
@RestController
class ConfigController {

	record Config(String clientId, String authority, String version) {
	}

	private final Config config;

	ConfigController(@Value("${JWT_AUDIENCE}") String clientId, @Value("${JWT_ISSUER}") String issuer,
			@Value("${APP_VERSION:local}") String version) {
		config = new Config(clientId, issuer.replaceFirst("/v2\\.0$", ""), version);
	}

	@GetMapping("/api/config")
	Config config() {
		return config;
	}
}
