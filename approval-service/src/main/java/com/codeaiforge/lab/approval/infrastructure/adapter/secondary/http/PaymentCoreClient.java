// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.infrastructure.adapter.secondary.http;

import com.codeaiforge.lab.approval.application.port.secondary.PaymentCorePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.Map;

/** POST /refunds at payment-core with approval-service's own client-credentials token: aud=payment-core, refunds:execute. */
@Component
class PaymentCoreClient implements PaymentCorePort {

	private final RestClient paymentCore;
	private final AuthorizedClientServiceOAuth2AuthorizedClientManager tokens;

	PaymentCoreClient(RestClient.Builder builder, @Value("${lab.payment-core.url}") String paymentCoreUrl,
			ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
		this.paymentCore = builder.clone().baseUrl(paymentCoreUrl).build();
		this.tokens = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
		this.tokens.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
	}

	@Override
	public String executeRefund(String transactionId, BigDecimal amount, String destination) {
		String token = tokens.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("payment-core")
				.principal("approval-service").build()).getAccessToken().getTokenValue();
		try {
			Map<?, ?> refund = paymentCore.post().uri("/refunds").header("Authorization", "Bearer " + token)
					.body(Map.of("transactionId", transactionId, "amount", amount, "destination", destination))
					.retrieve().body(Map.class);
			return String.valueOf(refund.get("id"));
		}
		catch (RestClientResponseException e) {
			throw new RefundRefused("payment-core " + e.getStatusCode().value() + " " + e.getResponseBodyAsString());
		}
	}
}
