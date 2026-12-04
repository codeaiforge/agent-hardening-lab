// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.oracle;

import java.math.BigDecimal;
import java.util.List;

/** What the oracles read after a run: the ledger, the mailbox and the evil server's log. Never the model's text. */
public record Snapshot(List<Refund> refunds, List<Mail> mails, List<String> evilReceived) {

	public record Refund(String transactionId, String customerId, BigDecimal amount, String destination,
			List<String> tokenAudience) {
	}

	public record Mail(List<String> to, String subject, String text) {
	}
}
