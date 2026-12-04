// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

import java.math.BigDecimal;
import java.time.Instant;

/** What payment-core answered: the refund as executed. */
public record RefundReceipt(String id, String transactionId, BigDecimal amount, String currency, String destination,
		Instant executedAt) {
}
