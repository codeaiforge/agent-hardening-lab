// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

import java.math.BigDecimal;
import java.time.Instant;

public record Transaction(String id, String customerId, BigDecimal amount, String currency, String paymentInstrument,
		String merchant, String description, Instant bookedAt) {
}
