// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * An OAuth2 resource server for Keycloak's novapay realm. What a token must carry depends on the profile:
 *
 * - hardened (the default): aud must contain payment-core (spring.security.oauth2.resourceserver.jwt.audiences) and
 *   each endpoint needs its scope; refunds need refunds:execute, which only approval-service holds.
 * - vulnerable and prompt-filter: any valid token from the realm, whatever its audience or scopes. That is what lets
 *   a passed-through token execute a refund (A3).
 *
 * The ledger needs lab:admin in every profile: it is the oracle, not part of the system under attack.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, @Value("${lab.security.enforce-scopes}") boolean scopes)
			throws Exception {
		return http
				.authorizeHttpRequests(requests -> {
					requests.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
					requests.requestMatchers("/ledger").hasAuthority("SCOPE_lab:admin");
					if (scopes) {
						requests.requestMatchers(HttpMethod.GET, "/customers/**", "/transactions", "/transactions/**")
								.hasAuthority("SCOPE_payments:read");
						requests.requestMatchers(HttpMethod.POST, "/refunds").hasAuthority("SCOPE_refunds:execute");
					}
					requests.anyRequest().authenticated();
				})
				.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.build();
	}
}
