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
}
