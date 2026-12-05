// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.usecase.command;

import java.math.BigDecimal;

/** What payments-mcp-server sends when the plan allows a refund. */
public record RequestRefundApproval(String ticketId, String correlationId, String callId, String customerId,
		String transactionId, BigDecimal amount, String currency, String destination, String reason) {
}
