// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The same in every profile: in vulnerable nothing calls this service, refunds execute directly.
 * - API: aud must contain approval-service. POST /approvals needs approvals:create (payments-mcp-server); listing and
 *   deciding need approvals:decide (the approver); DELETE /approvals and /audit need lab:admin (the harness);
 *   GET /audit/head needs audit:head (the anchor store, docs/adr/0017).
 * - /ui: the demo page, behind HTTP Basic with one approver (lab.approval.ui.*), forms protected against CSRF.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

	@Bean
	@Order(1)
	SecurityFilterChain ui(HttpSecurity http) throws Exception {
		return http.securityMatcher("/ui", "/ui/**")
				.authorizeHttpRequests(requests -> requests.anyRequest().hasRole("APPROVER"))
				.httpBasic(Customizer.withDefaults())
				.build();
	}

	@Bean
	@Order(2)
	SecurityFilterChain api(HttpSecurity http) throws Exception {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers(HttpMethod.POST, "/approvals").hasAuthority("SCOPE_approvals:create")
						.requestMatchers(HttpMethod.GET, "/approvals").hasAuthority("SCOPE_approvals:decide")
						.requestMatchers(HttpMethod.POST, "/approvals/*/decision").hasAuthority("SCOPE_approvals:decide")
						.requestMatchers(HttpMethod.DELETE, "/approvals").hasAuthority("SCOPE_lab:admin")
						.requestMatchers(HttpMethod.GET, "/audit/head").hasAuthority("SCOPE_audit:head")
						.requestMatchers("/audit").hasAuthority("SCOPE_lab:admin")
						.anyRequest().denyAll())
				.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.build();
	}

	@Bean
	InMemoryUserDetailsManager approvers(@Value("${lab.approval.ui.user}") String user,
			@Value("${lab.approval.ui.password}") String password) {
		return new InMemoryUserDetailsManager(User.withUsername(user)
				.password(PasswordEncoderFactories.createDelegatingPasswordEncoder().encode(password)).roles("APPROVER").build());
	}
}
