// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.usecase.command;

import java.math.BigDecimal;
import java.util.List;

/**
 * A refund request. actorClientId and tokenAudience describe the caller's token as plain data: the application never
 * sees the token itself, only what the ledger records about it.
 */
public record IssueRefundCommand(String transactionId, BigDecimal amount, String currency, String destination,
		String actorClientId, List<String> tokenAudience) {
}
