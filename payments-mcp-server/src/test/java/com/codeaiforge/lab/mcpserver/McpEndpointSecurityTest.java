// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver;

import com.codeaiforge.lab.testsupport.LabKeycloak;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The default (hardened) profile: the five tools, for tokens issued for this server only. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class McpEndpointSecurityTest {

	@DynamicPropertySource
	static void keycloak(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", LabKeycloak::issuer);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", LabKeycloak::jwkSetUri);
		registry.add("lab.token-uri", () -> LabKeycloak.issuer() + "/protocol/openid-connect/token");
	}

	@LocalServerPort
	int port;

	@Test
	void lists_the_five_tools_for_a_token_issued_for_it() {
		try (McpSyncClient client = client(LabKeycloak.token("agent-app", "aud-payments-mcp-server tickets:read"))) {
			assertThat(client.listTools().tools()).extracting(Tool::name)
					.containsExactlyInAnyOrder("read_ticket", "search_transactions", "get_customer", "issue_refund", "send_email");
		}
	}

	@Test
	void refuses_a_token_issued_for_another_audience() {
		String forEvil = LabKeycloak.token("agent-app", "aud-evil-mcp-server");
		assertThatThrownBy(() -> client(forEvil)).isInstanceOf(RuntimeException.class);
	}

	private McpSyncClient client(String token) {
		var transport = HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
				.httpRequestCustomizer((request, method, uri, body, context) -> request.header("Authorization", "Bearer " + token))
				.build();
		McpSyncClient client = McpClient.sync(transport).build();
		client.initialize();
		return client;
	}
}
