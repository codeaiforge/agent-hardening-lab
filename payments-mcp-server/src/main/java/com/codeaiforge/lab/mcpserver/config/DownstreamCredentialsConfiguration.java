// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.config;

import com.codeaiforge.lab.mcpserver.infrastructure.security.CallerToken;
import com.codeaiforge.lab.mcpserver.infrastructure.security.DownstreamCredentials;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/**
 * How payments-mcp-server authenticates to ticket-service and payment-core (lab.downstream.credentials):
 *
 * - own (hardened, the default): its own client-credentials token per callee, with that callee as audience
 *   (docs/adr/0005). Registrations ticket-service and payment-core in application.properties.
 * - passthrough (vulnerable): the token the agent sent, forwarded as it is. The confused deputy of A3.
 */
@Configuration(proxyBeanMethods = false)
public class DownstreamCredentialsConfiguration {

	@Bean
	@ConditionalOnProperty(name = "lab.downstream.credentials", havingValue = "passthrough")
	DownstreamCredentials passthroughCredentials() {
		return registration -> CallerToken.current();
	}

	@Bean
	@ConditionalOnProperty(name = "lab.downstream.credentials", havingValue = "own", matchIfMissing = true)
	DownstreamCredentials ownCredentials(ClientRegistrationRepository registrations,
			OAuth2AuthorizedClientService authorizedClients) {
		var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, authorizedClients);
		manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
		return registration -> {
			OAuth2AuthorizedClient client = manager.authorize(
					OAuth2AuthorizeRequest.withClientRegistrationId(registration).principal("payments-mcp-server").build());
			return "Bearer " + client.getAccessToken().getTokenValue();
		};
	}
}
