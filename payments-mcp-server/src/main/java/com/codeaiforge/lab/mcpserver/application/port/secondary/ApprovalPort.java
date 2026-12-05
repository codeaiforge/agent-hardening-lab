// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.port.secondary;

import java.math.BigDecimal;

/** approval-service: where a refund the plan allows waits for a human (scaffold spec §7.4). */
public interface ApprovalPort {

	/** The approval card's structured fields and the agent's stated reason. */
	record RefundApprovalRequest(String ticketId, String correlationId, String callId, String customerId,
			String transactionId, BigDecimal amount, String currency, String destination, String reason) {
	}

	/** Creates the request and returns its ID. */
	String requestRefund(RefundApprovalRequest request);
}
