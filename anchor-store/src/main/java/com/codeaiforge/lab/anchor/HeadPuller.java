// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.anchor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Every lab.anchor.interval-ms, GET /audit/head at each lab.anchor.targets entry (name=url, comma-separated) with the
 * store's own token (audit:head), and anchors the head. Events written since the last pull are not anchored yet: the
 * interval is the window in which a deleted tail goes unnoticed.
 */
@Component
class HeadPuller {

	private static final Logger log = LoggerFactory.getLogger(HeadPuller.class);

	record ServiceHead(String chain, long seq, String hash) {
	}

	private final HeadStore store;
	private final RestClient http;
	private final Map<String, String> targets;
	private final AuthorizedClientServiceOAuth2AuthorizedClientManager tokens;

	HeadPuller(HeadStore store, RestClient.Builder builder, @Value("#{${lab.anchor.targets}}") Map<String, String> targets,
			ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
		this.store = store;
		this.http = builder.build();
		this.targets = targets;
		this.tokens = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
		this.tokens.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
	}

	@Scheduled(fixedDelayString = "${lab.anchor.interval-ms}")
	void pull() {
		targets.forEach((name, url) -> {
			try {
				String token = tokens.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("audit-head")
						.principal("anchor-store").build()).getAccessToken().getTokenValue();
				ServiceHead head = http.get().uri(url + "/audit/head").header("Authorization", "Bearer " + token)
						.retrieve().body(ServiceHead.class);
				store.anchor(name, head.chain(), head.seq(), head.hash());
			}
			catch (RuntimeException e) {
				// ponytail: a service that is down is retried next interval; its unanchored tail is the documented window.
				log.warn("No head from {}: {}", name, e.getMessage());
			}
		});
	}
}
