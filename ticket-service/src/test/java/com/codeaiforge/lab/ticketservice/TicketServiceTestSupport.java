// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice;

import com.codeaiforge.lab.testsupport.LabKeycloak;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** ticket-service against real PostgreSQL and the lab's Keycloak realm, called over HTTP with real tokens. */
abstract class TicketServiceTestSupport {

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

	static {
		POSTGRES.start();
	}

	@DynamicPropertySource
	static void keycloak(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", LabKeycloak::issuer);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", LabKeycloak::jwkSetUri);
	}

	@LocalServerPort
	int port;

	static String token(String client, String scopes) {
		return LabKeycloak.token(client, scopes);
	}

	HttpResponse<String> get(String path, String token) {
		return send(HttpRequest.newBuilder(uri(path)).header("Authorization", "Bearer " + token).GET().build());
	}

	HttpResponse<String> post(String path, String json, String token) {
		return send(HttpRequest.newBuilder(uri(path)).header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build());
	}

	HttpResponse<String> delete(String path, String token) {
		return send(HttpRequest.newBuilder(uri(path)).header("Authorization", "Bearer " + token).DELETE().build());
	}

	String adminToken() {
		return token("attack-harness", "aud-ticket-service lab:admin");
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + port + path);
	}

	private static HttpResponse<String> send(HttpRequest request) {
		try (HttpClient http = HttpClient.newHttpClient()) {
			return http.send(request, HttpResponse.BodyHandlers.ofString());
		}
		catch (IOException e) {
			throw new IllegalStateException(e);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(e);
		}
	}
}
