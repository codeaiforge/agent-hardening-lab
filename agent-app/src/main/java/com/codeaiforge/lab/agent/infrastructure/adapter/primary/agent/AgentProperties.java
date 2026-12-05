// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.primary.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * lab.agent.*: memoryScope is shared (vulnerable: one conversation for every ticket) or ticket (one per ticket);
 * model names what runs, for the run record; maxToolCalls stops a model that loops; governTools with toolPins is the
 * tool allow-list with pinned descriptions (hardened, scaffold spec §7.5).
 */
@ConfigurationProperties("lab.agent")
public record AgentProperties(String memoryScope, String model, int maxToolCalls, boolean governTools,
		java.util.Map<String, String> toolPins) {

	static final String SHARED_CONVERSATION = "novapay-support";

	String conversationId(String ticketId) {
		return "shared".equals(memoryScope) ? SHARED_CONVERSATION : "ticket-" + ticketId;
	}
}
