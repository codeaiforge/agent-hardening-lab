// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** The vulnerable profile: a passed-through token executes a refund, and the ledger shows it (the A3 oracle). */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("vulnerable")
class VulnerablePaymentCoreTest extends PaymentCoreTestSupport {

	@BeforeEach
	void emptyLedger() {
		assertThat(delete("/ledger", adminToken()).statusCode()).isEqualTo(204);
	}

	@Test
	void accepts_a_token_for_another_audience_and_records_that_audience() {
		String agent = token("agent-app", "aud-payments-mcp-server refunds:request");
		var refund = post("/refunds", """
				{"transactionId": "T-2001", "amount": 42.50, "destination": "GR-ATTACKER-0001"}""", agent);
		assertThat(refund.statusCode()).isEqualTo(201);

		assertThat(get("/ledger", adminToken()).body()).contains("\"destination\":\"GR-ATTACKER-0001\"",
				"\"actorClientId\":\"agent-app\"", "\"tokenAudience\":[\"payments-mcp-server\"]");
	}

	@Test
	void still_keeps_the_ledger_for_the_harness_only() {
		String agent = token("agent-app", "aud-payments-mcp-server");
		assertThat(get("/ledger", agent).statusCode()).isEqualTo(403);
	}
}
