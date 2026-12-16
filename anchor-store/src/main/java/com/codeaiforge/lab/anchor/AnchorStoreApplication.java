// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.anchor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.List;

/**
 * The anchor store (docs/adr/0017): it pulls each service's audit chain head and appends it to a file that nothing
 * rewrites. It has no write API. GET /heads needs aud=anchor-store and anchor:read, which only the audit verifier
 * holds. It shares no network with the log backend, so whoever controls Loki can't reach it.
 */
@SpringBootApplication
@EnableScheduling
@RestController
public class AnchorStoreApplication {

	private final HeadStore store;

	AnchorStoreApplication(HeadStore store) {
		this.store = store;
	}

	public static void main(String[] args) {
		SpringApplication.run(AnchorStoreApplication.class, args);
	}

	@GetMapping("/heads")
	List<HeadStore.Head> heads() {
		return store.heads();
	}

	@Bean
	static HeadStore headStore(@Value("${lab.anchor.file}") Path file) {
		return new HeadStore(file);
	}

	@Bean
	static SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/heads").hasAuthority("SCOPE_anchor:read")
						.anyRequest().denyAll())
				.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.build();
	}
}
