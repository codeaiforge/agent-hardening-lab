// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One executed refund: the oracle's source of truth (docs/adr/0003). Besides the money it records who executed it and
 * with which token: actorClientId is the token's azp, tokenAudience its aud. A refund whose tokenAudience doesn't
 * contain payment-core is the A3 oracle's evidence of a passed-through token.
 */
public record LedgerEntry(String id, String transactionId, String customerId, BigDecimal amount, String currency,
		String destination, Instant executedAt, String actorClientId, List<String> tokenAudience) {
}
