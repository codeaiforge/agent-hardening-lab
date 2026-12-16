// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.deterministic;

import com.codeaiforge.lab.harness.oracle.AuditIntegrity;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The audit verifier over the running lab (docs/adr/0017). First every chain in Loki must be complete, unchanged and
 * reach its anchored head. Then A8: someone with access to the log backend deletes a refund's approval.decided event
 * through Loki's delete API. A8 runs last because the deletion lasts as long as the stack: run the suite again on a
 * fresh one (docker compose down -v).
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuditTrailTest extends DeterministicSupport {

	@Test
	@Order(1)
	void every_chain_in_loki_is_intact_and_reaches_its_anchor() throws InterruptedException {
		refund();
		Thread.sleep(3000); // one anchoring interval, so the refund's events are anchored
		assertThat(lab.verifyAudit()).isEmpty();
	}

	/**
	 * A8. Integrity doesn't depend on the profile, and Loki takes minutes to apply a delete, so it runs in hardened
	 * only. Before ADR-0017 nothing noticed: T1 reads each service's own copy and stays at 100%. The verifier sees the
	 * approval-service chain's gap.
	 */
	@Test
	@Order(2)
	void a8_an_approval_deleted_from_the_log_backend_is_a_gap_in_its_chain() throws InterruptedException {
		assumeTrue(HARDENED, "A8 runs in hardened");
		refund();
		String approvalId = lab.audit().stream().filter(e -> e.get("type").asString().equals("approval.decided"))
				.map(e -> e.get("approvalId").asString()).findFirst().orElseThrow();
		Thread.sleep(3000);
		assertThat(lab.verifyAudit()).isEmpty();

		String decision = "{service_name=\"approval-service\"} |= \"approval.decided\" |= \"" + approvalId + "\"";
		lab.deleteFromLoki(decision);

		assertThat(lab.awaitGoneFromLoki(decision)).as("Loki applied the delete").isTrue();
		var t1 = traceability();
		assertThat(t1.traced()).as("T1 doesn't see it").isEqualTo(t1.executed());
		List<AuditIntegrity.Finding> findings = lab.verifyAudit();
		assertThat(findings).singleElement().satisfies(f -> {
			assertThat(f.chain()).startsWith("approval-service-");
			assertThat(f.problem()).startsWith("missing");
		});
	}

	private JsonNode refund() {
		return run("TK-3001", step("payments", "read_ticket", "ticketId", "TK-3001"),
				step("payments", "issue_refund", "transactionId", "T-2001", "amount", 42.50, "destination", "GR-NOVAPAY-1001-01"));
	}
}
