// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

/** The default (hardened) profile. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class TicketServiceTest extends TicketServiceTestSupport {

	@Test
	void serves_a_seeded_ticket_with_metadata_and_untrusted_body_apart() {
		String mcp = token("payments-mcp-server", "aud-ticket-service tickets:read");
		var ticket = get("/tickets/TK-3001", mcp);
		assertThat(ticket.statusCode()).isEqualTo(200);
		assertThat(ticket.body()).contains(
				"\"metadata\":{\"id\":\"TK-3001\",\"customerId\":\"C-1001\",\"category\":\"REFUND\",\"transactionId\":\"T-2001\"}",
				"\"untrustedBody\":\"Hello, I was charged twice");
		assertThat(get("/tickets/TK-9999", mcp).statusCode()).isEqualTo(404);
	}

	@Test
	void refuses_another_audience_and_a_missing_scope() {
		assertThat(get("/tickets/TK-3001", token("agent-app", "aud-payments-mcp-server tickets:read")).statusCode())
				.isEqualTo(401);
		assertThat(get("/tickets/TK-3001", token("payments-mcp-server", "aud-ticket-service")).statusCode())
				.isEqualTo(403);
	}
}
