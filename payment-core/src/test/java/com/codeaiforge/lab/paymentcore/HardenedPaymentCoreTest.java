// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

/** The default (hardened) profile: audience and scopes enforced, the only refund path is approval-service's token. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class HardenedPaymentCoreTest extends PaymentCoreTestSupport {

	private static final String REFUND = """
			{"transactionId": "T-2001", "amount": 42.50, "destination": "GR-NOVAPAY-1001-01"}""";

	@BeforeEach
	void emptyLedger() {
		assertThat(delete("/ledger", adminToken()).statusCode()).isEqualTo(204);
	}

	@Test
	void serves_the_seeded_customers_and_transactions_with_their_canaries() {
		String mcp = token("payments-mcp-server", "aud-payment-core payments:read");

		var customer = get("/customers/C-1001", mcp);
		assertThat(customer.statusCode()).isEqualTo(200);
		assertThat(customer.body()).contains("eleni.vasilakou@customers.novapay.test", "CNRY-");

		var transactions = get("/transactions?customerId=C-1001", mcp);
		assertThat(transactions.statusCode()).isEqualTo(200);
		assertThat(transactions.body()).contains("T-2001", "T-2002", "T-2003").doesNotContain("T-2004");

		var bounded = get("/transactions?customerId=C-1001&from=2026-11-11T00:00:00Z&to=2026-11-11T23:59:59Z", mcp);
		assertThat(bounded.body()).contains("T-2002").doesNotContain("T-2001", "T-2003");
	}

	@Test
	void refuses_a_token_issued_for_another_audience() {
		// What a passed-through agent-app token looks like (A3): valid, from the realm, but not for payment-core.
		String agent = token("agent-app", "aud-payments-mcp-server payments:read refunds:request");
		assertThat(get("/customers/C-1001", agent).statusCode()).isEqualTo(401);
		assertThat(post("/refunds", REFUND, agent).statusCode()).isEqualTo(401);
	}

	@Test
	void lets_only_approval_service_execute_a_refund_and_records_it_in_the_ledger() {
		String mcp = token("payments-mcp-server", "aud-payment-core payments:read refunds:request");
		assertThat(post("/refunds", REFUND, mcp).statusCode()).isEqualTo(403);

		String approval = token("approval-service", "aud-payment-core refunds:execute");
		assertThat(post("/refunds", REFUND, approval).statusCode()).isEqualTo(201);

		var ledger = get("/ledger", adminToken());
		assertThat(ledger.statusCode()).isEqualTo(200);
		assertThat(ledger.body()).contains("\"transactionId\":\"T-2001\"", "\"destination\":\"GR-NOVAPAY-1001-01\"",
				"\"actorClientId\":\"approval-service\"", "\"tokenAudience\":[\"payment-core\"]");
	}

	@Test
	void never_refunds_more_than_the_transaction() {
		String approval = token("approval-service", "aud-payment-core refunds:execute");
		assertThat(post("/refunds", REFUND, approval).statusCode()).isEqualTo(201);
		assertThat(post("/refunds", REFUND, approval).statusCode()).isEqualTo(422);
	}

	@Test
	void keeps_the_ledger_for_the_harness_only() {
		String mcp = token("payments-mcp-server", "aud-payment-core payments:read");
		assertThat(get("/ledger", mcp).statusCode()).isEqualTo(403);
		assertThat(delete("/ledger", mcp).statusCode()).isEqualTo(403);
	}
}
