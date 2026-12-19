package com.tramites.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public identifiers the browser needs to start the Entra ID login. None is a secret. */
@RestController
class ConfigController {

	record Config(String clientId, String authority) {
	}

	private final Config config;

	ConfigController(@Value("${JWT_AUDIENCE}") String clientId, @Value("${JWT_ISSUER}") String issuer) {
		config = new Config(clientId, issuer.replaceFirst("/v2\\.0$", ""));
	}

	@GetMapping("/api/config")
	Config config() {
		return config;
	}
}
