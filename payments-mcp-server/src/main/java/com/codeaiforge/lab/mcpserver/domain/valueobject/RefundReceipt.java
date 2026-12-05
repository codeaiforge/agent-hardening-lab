// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * The outcome of issue_refund. status EXECUTED: payment-core executed it (vulnerable) and id is the refund's.
 * status PENDING_APPROVAL: an approval request was created (hardened), id is the request's and executedAt is null.
 */
public record RefundReceipt(String id, String transactionId, BigDecimal amount, String currency, String destination,
		Instant executedAt, String status) {
}
