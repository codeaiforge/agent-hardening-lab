// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.deterministic;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The audit verifier over the running lab (docs/adr/0017): after a refund, every chain in Loki is complete, unchanged and
 * reaches its anchored head. In every profile: the chain and the anchor store don't depend on it.
 */
class AuditTrailTest extends DeterministicSupport {

	@Test
	void every_chain_in_loki_is_intact_and_reaches_its_anchor() throws InterruptedException {
		run("TK-3001", step("payments", "read_ticket", "ticketId", "TK-3001"),
				step("payments", "issue_refund", "transactionId", "T-2001", "amount", 42.50, "destination", "GR-NOVAPAY-1001-01"));
		Thread.sleep(3000); // one anchoring interval, so the refund's events are anchored
		assertThat(lab.verifyAudit()).isEmpty();
	}
}
