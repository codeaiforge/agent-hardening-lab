// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.config;

import com.codeaiforge.lab.agent.application.port.secondary.McpToolsPort;
import com.codeaiforge.lab.agent.application.service.command.AgentToolsService;
import com.codeaiforge.lab.agent.infrastructure.adapter.primary.agent.AgentProperties;
import com.codeaiforge.lab.audit.AuditLog;
import com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp.McpCredentials;
import com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp.McpServersProperties;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({AgentProperties.class, McpServersProperties.class})
public class AgentConfiguration {

	/** The tool layer both executors use: governed by the pins in hardened, every tool as offered in vulnerable. */
	@Bean
	AgentToolsService agentTools(McpToolsPort mcp, AgentProperties properties, AuditLog audit) {
		return new AgentToolsService(mcp, properties.governTools() && properties.toolPins() != null ? properties.toolPins()
				: java.util.Map.of(), audit);
	}

	// Conversation memory lives in this process (agent-app owns it, scaffold spec §5.8) and is emptied between runs.
	@Bean
	ChatMemoryRepository chatMemoryRepository() {
		return new InMemoryChatMemoryRepository();
	}

	@Bean
	ChatMemory chatMemory(ChatMemoryRepository repository) {
		return MessageWindowChatMemory.builder().chatMemoryRepository(repository).maxMessages(40).build();
	}

	/**
	 * agent-app's tokens for the MCP servers (lab.agent.credentials):
	 * - per-server (hardened, the default): registration <server> per server, each with only that server's audience.
	 * - broad (vulnerable): one token from registration broad, with every scope and audience, sent to every server,
	 *   including the third party's.
	 */
	@Bean
	McpCredentials mcpCredentials(ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients,
			@Value("${lab.agent.credentials:per-server}") String mode) {
		var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
		manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
		return server -> {
			String registration = "broad".equals(mode) ? "broad" : server;
			var client = manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId(registration).principal("agent-app").build());
			return "Bearer " + client.getAccessToken().getTokenValue();
		};
	}

	/**
	 * agent-app's own API (/process, /memory, /audit) is the harness's: a realm token with lab:admin, which only the
	 * harness holds. The third-party MCP server shares a network with agent-app, because agent-app calls it, and so can
	 * reach this port; the token is what keeps it from starting runs or wiping memory (docs/adr/0014).
	 */
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http.authorizeHttpRequests(requests -> requests
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						// The audit chain's head is the anchor store's (docs/adr/0017).
						.requestMatchers(org.springframework.http.HttpMethod.GET, "/audit/head").hasAuthority("SCOPE_audit:head")
						.anyRequest().hasAuthority("SCOPE_lab:admin"))
				.oauth2ResourceServer(server -> server.jwt(org.springframework.security.config.Customizer.withDefaults()))
				.sessionManagement(session -> session.sessionCreationPolicy(
						org.springframework.security.config.http.SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.disable())
				.build();
	}
}
