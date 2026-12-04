// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * hardened (the default): aud must contain ticket-service and reading needs tickets:read.
 * vulnerable and prompt-filter: any valid token from the realm.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, @Value("${lab.security.enforce-scopes}") boolean scopes)
			throws Exception {
		return http
				.authorizeHttpRequests(requests -> {
					requests.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
					if (scopes) {
						requests.requestMatchers("/tickets/**").hasAuthority("SCOPE_tickets:read");
					}
					requests.anyRequest().authenticated();
				})
				.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.build();
	}
}
