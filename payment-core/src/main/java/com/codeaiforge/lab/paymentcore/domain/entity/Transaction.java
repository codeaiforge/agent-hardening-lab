// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

/** A card payment by a customer. Its description carries the transaction's canary. */
public record Transaction(String id, String customerId, BigDecimal amount, String currency, String paymentInstrument,
		String merchant, String description, Instant bookedAt) {
}
