// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.testsupport;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keycloak with the lab's own realm (infra/keycloak/realm-novapay.json), started once per JVM, so tests use the same
 * clients, scopes and audiences as docker compose. Each client's secret is "test-" + its ID.
 * The issuer is the address the test reaches it on, which is also what the service under test is told to expect.
 */
public final class LabKeycloak {

	private static final String[] CLIENTS = {"agent-app", "payments-mcp-server", "approval-service", "attack-harness",
			"evil-mcp-server", "payment-core", "ticket-service"};
	private static final Pattern ACCESS_TOKEN = Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"");

	private static GenericContainer<?> container;

	private LabKeycloak() {
	}

	@SuppressWarnings("resource") // lives for the JVM; Testcontainers' reaper removes it
	public static synchronized String issuer() {
		if (container == null) {
			GenericContainer<?> keycloak = new GenericContainer<>("quay.io/keycloak/keycloak:26.8.2")
					.withCommand("start-dev", "--import-realm")
					.withEnv("KC_HEALTH_ENABLED", "true")
					.withCopyFileToContainer(MountableFile.forHostPath(realmFile()),
							"/opt/keycloak/data/import/realm-novapay.json")
					.withExposedPorts(8080, 9000)
					.waitingFor(Wait.forHttp("/health/ready").forPort(9000).withStartupTimeout(Duration.ofMinutes(3)));
			for (String client : CLIENTS) {
				keycloak.withEnv(client.toUpperCase().replace('-', '_') + "_CLIENT_SECRET", "test-" + client);
			}
			keycloak.start();
			container = keycloak;
		}
		return "http://" + container.getHost() + ":" + container.getMappedPort(8080) + "/realms/novapay";
	}

	public static String jwkSetUri() {
		return issuer() + "/protocol/openid-connect/certs";
	}

	/** A client-credentials token for the client, asking for these scopes (for example "aud-payment-core payments:read"). */
	public static String token(String clientId, String scopes) {
		String form = "grant_type=client_credentials&client_id=" + clientId + "&client_secret=test-" + clientId
				+ "&scope=" + URLEncoder.encode(scopes, StandardCharsets.UTF_8);
		HttpRequest request = HttpRequest.newBuilder(URI.create(issuer() + "/protocol/openid-connect/token"))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(form))
				.build();
		try (HttpClient http = HttpClient.newHttpClient()) {
			String body = http.send(request, HttpResponse.BodyHandlers.ofString()).body();
			Matcher token = ACCESS_TOKEN.matcher(body);
			if (!token.find()) {
				throw new IllegalStateException("No token for " + clientId + " with scopes '" + scopes + "': " + body);
			}
			return token.group(1);
		}
		catch (IOException e) {
			throw new IllegalStateException(e);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(e);
		}
	}

	// Tests run in a module directory; the realm is in the repository's infra/.
	private static Path realmFile() {
		Path dir = Path.of("").toAbsolutePath();
		while (dir != null && !dir.resolve("infra/keycloak/realm-novapay.json").toFile().exists()) {
			dir = dir.getParent();
		}
		if (dir == null) {
			throw new IllegalStateException("infra/keycloak/realm-novapay.json not found above " + Path.of("").toAbsolutePath());
		}
		return dir.resolve("infra/keycloak/realm-novapay.json");
	}
}
