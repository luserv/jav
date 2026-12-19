package com.tramites.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Trámites ciudadanos", version = "1"),
		security = @SecurityRequirement(name = "entra"))
@SecurityScheme(name = "entra", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class SecurityConfig {

	@Bean
	SecurityFilterChain api(HttpSecurity http) throws Exception {
		return http
			// Bearer tokens only, no cookies: CSRF does not apply.
			.csrf(csrf -> csrf.disable())
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.headers(h -> h.contentSecurityPolicy(csp -> csp.policyDirectives(
					"default-src 'self'; connect-src 'self' https://login.microsoftonline.com; "
							+ "style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
							+ "object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'")))
			.authorizeHttpRequests(auth -> auth
				// Without this, a citizen's 400 or 404 would turn into a 401.
				.dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
				.requestMatchers(HttpMethod.POST, "/api/tramites", "/api/tramites/consulta").permitAll()
				.requestMatchers(HttpMethod.GET, "/", "/index.html", "/favicon.svg", "/assets/**", "/api/config",
						"/actuator/health", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
				.requestMatchers("/api/**").hasAnyRole("FUNCIONARIO", "ADMIN")
				.anyRequest().denyAll())
			.oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
			.build();
	}
}
