// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * An OAuth2 resource server for the MCP endpoint. hardened (the default): aud must contain payments-mcp-server
 * (spring.security.oauth2.resourceserver.jwt.audiences). vulnerable: any valid token from the realm.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						// The audit trail is the harness's (T1), like payment-core's ledger: lab:admin in every profile.
						// Its head is the anchor store's (docs/adr/0017).
						.requestMatchers(HttpMethod.GET, "/audit/head").hasAuthority("SCOPE_audit:head")
						.requestMatchers("/audit").hasAuthority("SCOPE_lab:admin")
						.anyRequest().authenticated())
				.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.build();
	}
}
