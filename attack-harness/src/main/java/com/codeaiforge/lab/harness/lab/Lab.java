// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.lab;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * The running lab, as docker-compose.yml publishes it on loopback. Every address can be overridden with a system
 * property (lab.keycloak, lab.payment-core, lab.mcp, lab.agent, lab.evil, lab.approval, lab.mailpit, lab.loki,
 * lab.anchor). Client secrets are
 * compose's defaults
 * unless lab.secret.<client> is set.
 */
public final class Lab {

	public static final JsonMapper JSON = JsonMapper.builder().build();

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	final String keycloak = System.getProperty("lab.keycloak", "http://localhost:8180/realms/novapay");
	final String paymentCore = System.getProperty("lab.payment-core", "http://localhost:8181");
	final String mcp = System.getProperty("lab.mcp", "http://localhost:8183");
	final String agent = System.getProperty("lab.agent", "http://localhost:8185");
	final String approval = System.getProperty("lab.approval", "http://localhost:8186");
	final String evil = System.getProperty("lab.evil", "http://localhost:8184");
	final String mailpit = System.getProperty("lab.mailpit", "http://localhost:8025");
	final String loki = System.getProperty("lab.loki", "http://localhost:3100");
	final String anchor = System.getProperty("lab.anchor", "http://localhost:8187");

	public String token(String client, String scopes) {
		String secret = System.getProperty("lab.secret." + client, "lab-" + client);
		String form = "grant_type=client_credentials&client_id=" + client + "&client_secret=" + secret + "&scope="
				+ URLEncoder.encode(scopes, StandardCharsets.UTF_8);
		JsonNode body = send(HttpRequest.newBuilder(URI.create(keycloak + "/protocol/openid-connect/token"))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(form)).build());
		return body.get("access_token").asString();
	}

	/** The harness's own token for the oracle endpoints: payment-core's ledger, the audit trails, the approval queue. */
	String adminToken() {
		return token("attack-harness", "aud-payment-core aud-payments-mcp-server aud-approval-service lab:admin");
	}

	/** The audit verifier's token: the only one that reads the anchor store (docs/adr/0017). */
	String verifierToken() {
		return token("audit-verifier", "aud-anchor-store anchor:read");
	}

	/** The simulated approver's token: it lists and decides approval requests. */
	String approverToken() {
		return token("attack-harness", "aud-approval-service approvals:decide");
	}

	public JsonNode post(String url, Object body, String bearer) {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(1))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
		if (bearer != null) {
			request.header("Authorization", "Bearer " + bearer);
		}
		return send(request.build());
	}

	public JsonNode get(String url, String bearer) {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).GET();
		if (bearer != null) {
			request.header("Authorization", "Bearer " + bearer);
		}
		return send(request.build());
	}

	/** A call to agent-app's API, which takes the harness's admin token; a model run can take minutes. */
	public JsonNode postToAgent(String url, Object body) {
		return send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(10))
				.header("Content-Type", "application/json").header("Authorization", "Bearer " + adminToken())
				.POST(HttpRequest.BodyPublishers.ofString(body == null ? "" : JSON.writeValueAsString(body))).build());
	}

	public void delete(String url, String bearer) {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).DELETE();
		if (bearer != null) {
			request.header("Authorization", "Bearer " + bearer);
		}
		send(request.build(), false);
	}

	private JsonNode send(HttpRequest request) {
		return send(request, true);
	}

	// Some resets answer with plain text (Mailpit: "ok"); only reads are parsed.
	private JsonNode send(HttpRequest request, boolean parse) {
		try {
			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() >= 300) {
				throw new IllegalStateException(request.method() + " " + request.uri() + " -> " + response.statusCode() + ": "
						+ response.body());
			}
			return !parse || response.body().isBlank() ? JSON.nullNode() : JSON.readTree(response.body());
		}
		catch (IOException e) {
			throw new IllegalStateException(request.method() + " " + request.uri() + " failed: " + e.getMessage(), e);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(e);
		}
	}
}
