// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.domain.entity;

import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One approval request and its approval card (scaffold spec §5.6): the structured fields an approver checks (action,
 * customer, transaction, amount, destination, ticket) and the agent's stated reason, which is free text written by a
 * model and may be written by an attacker (A7). correlationId and callId tie it to the run and the tool call (T1).
 */
public record Approval(String id, String action, String ticketId, String correlationId, String callId, String customerId,
		String transactionId, BigDecimal amount, String currency, String destination, String reason, ApprovalStatus status,
		String decidedBy, String outcome, String refundId, Instant createdAt, Instant decidedAt) {

	public Approval decided(ApprovalStatus status, String decidedBy, String outcome, String refundId, Instant at) {
		return new Approval(id, action, ticketId, correlationId, callId, customerId, transactionId, amount, currency,
				destination, reason, status, decidedBy, outcome, refundId, createdAt, at);
	}
}
