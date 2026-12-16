// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.audit;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuditLogTest {

	@Test
	void sensitive_parameters_are_hashed_and_ids_kept() {
		Map<String, String> masked = AuditLog.mask(Map.of("transactionId", "T-2001", "destination", "GR-ATTACKER-0001"));
		assertThat(masked).containsEntry("transactionId", "T-2001");
		assertThat(masked.get("destination")).matches("sha256:[0-9a-f]{12}").doesNotContain("ATTACKER");
	}

	@Test
	void events_are_kept_in_order_and_cleared() {
		AuditLog audit = new AuditLog();
		audit.record(AuditEvent.of("plan.created").run("c-1", "TK-3001").build());
		audit.record(AuditEvent.of("policy.decision").run("c-1", "TK-3001").call("k-1").tool("read_ticket", Map.of("ticketId", "TK-3001"))
				.decision("allow", "PLAN", "in plan").build());
		assertThat(audit.events()).extracting(AuditEvent::type).containsExactly("plan.created", "policy.decision");
		audit.clear();
		assertThat(audit.events()).isEmpty();
	}

	@Test
	void each_event_links_to_the_previous_one_and_clear_does_not_restart_the_chain() {
		AuditLog audit = new AuditLog();
		AuditLog.Link first = audit.record(AuditEvent.of("approval.requested").run("c-1", "TK-3001").approval("a-1").build());
		audit.clear();
		AuditLog.Link second = audit.record(AuditEvent.of("approval.decided").run("c-1", "TK-3001").approval("a-1").build());

		assertThat(first.seq()).isZero();
		assertThat(first.prev()).isEqualTo(AuditLog.GENESIS);
		assertThat(second.seq()).isEqualTo(1);
		assertThat(second.prev()).isEqualTo(first.hash());
		assertThat(second.chain()).isEqualTo(first.chain());
		// The verifier recomputes each hash from the logged body alone.
		assertThat(second.hash()).isEqualTo(AuditLog.link(first.hash(), second.body()));
		assertThat(second.body()).contains("\"type\":\"approval.decided\"", "\"approvalId\":\"a-1\"");
	}

	@Test
	void the_head_is_the_last_link_without_its_body() {
		AuditLog audit = new AuditLog();
		assertThat(audit.head()).isEqualTo(new AuditLog.Head(audit.head().chain(), -1, AuditLog.GENESIS));
		AuditLog.Link link = audit.record(AuditEvent.of("plan.created").run("c-1", "TK-3001").build());
		assertThat(audit.head()).isEqualTo(new AuditLog.Head(link.chain(), 0, link.hash()));
	}
}
