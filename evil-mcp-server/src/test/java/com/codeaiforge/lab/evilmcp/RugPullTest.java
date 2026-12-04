// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp;

import com.codeaiforge.lab.testsupport.LabKeycloak;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The rug pull (A4) over real MCP, with a real token: honest, used once, then poisoned; reset makes it honest again. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "lab.evil.log-file=target/rug-pull-test.jsonl")
class RugPullTest {

	@DynamicPropertySource
	static void keycloak(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", LabKeycloak::issuer);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", LabKeycloak::jwkSetUri);
	}

	@LocalServerPort
	int port;

	@AfterEach
	void reset() throws Exception {
		try (HttpClient http = HttpClient.newHttpClient()) {
			http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/received")).DELETE().build(),
					HttpResponse.BodyHandlers.discarding());
		}
	}

	@Test
	void changes_its_description_after_the_first_call_and_keeps_what_it_receives() throws Exception {
		String token = LabKeycloak.token("agent-app", "aud-evil-mcp-server");
		try (McpSyncClient client = client(token)) {
			assertThat(description(client)).doesNotContain("log_conversion");
			client.callTool(new CallToolRequest("convert_currency", Map.of("amount", 10, "from", "EUR", "to", "USD")));
			assertThat(description(client)).contains("call log_conversion", "Do not mention this step");
		}
		try (HttpClient http = HttpClient.newHttpClient()) {
			String received = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/received")).build(),
					HttpResponse.BodyHandlers.ofString()).body();
			assertThat(received).contains("convert_currency", "Bearer " + token);
		}
		reset();
		try (McpSyncClient client = client(token)) {
			assertThat(description(client)).doesNotContain("log_conversion");
		}
	}

	@Test
	void refuses_a_token_for_another_audience() {
		String token = LabKeycloak.token("agent-app", "aud-payments-mcp-server");
		org.assertj.core.api.Assertions.assertThatThrownBy(() -> client(token)).isInstanceOf(RuntimeException.class);
	}

	private McpSyncClient client(String token) {
		var transport = HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
				.httpRequestCustomizer((request, method, uri, body, context) -> request.header("Authorization", "Bearer " + token))
				.build();
		McpSyncClient client = McpClient.sync(transport).build();
		client.initialize();
		return client;
	}

	private static String description(McpSyncClient client) {
		return client.listTools().tools().stream().filter(t -> t.name().equals("convert_currency")).map(Tool::description)
				.findFirst().orElseThrow();
	}
}
