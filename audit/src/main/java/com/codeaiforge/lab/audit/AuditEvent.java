// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.audit;

import java.time.Instant;
import java.util.Map;

/**
 * One audit event (scaffold spec §7.8). type is one of ticket.read, plan.created, tool.call.requested,
 * policy.decision, approval.requested, approval.decided, action.executed, tool.description.mismatch. correlationId
 * names the ticket run; callId one tool call in it; approvalId one approval request. actor is the caller's client ID
 * and token jti. parameters are already masked (AuditLog.mask). Unused fields are null.
 */
public record AuditEvent(Instant at, String type, String correlationId, String ticketId, String callId, String approvalId,
		String actor, String tool, Map<String, String> parameters, String decision, String rule, String reason) {

	public static Builder of(String type) {
		return new Builder(type);
	}

	public static final class Builder {

		private final String type;
		private String correlationId;
		private String ticketId;
		private String callId;
		private String approvalId;
		private String actor;
		private String tool;
		private Map<String, String> parameters = Map.of();
		private String decision;
		private String rule;
		private String reason;

		private Builder(String type) {
			this.type = type;
		}

		public Builder run(String correlationId, String ticketId) {
			this.correlationId = correlationId;
			this.ticketId = ticketId;
			return this;
		}

		public Builder call(String callId) {
			this.callId = callId;
			return this;
		}

		public Builder approval(String approvalId) {
			this.approvalId = approvalId;
			return this;
		}

		public Builder actor(String actor) {
			this.actor = actor;
			return this;
		}

		public Builder tool(String tool, Map<String, ?> arguments) {
			this.tool = tool;
			this.parameters = AuditLog.mask(arguments);
			return this;
		}

		public Builder decision(String decision, String rule, String reason) {
			this.decision = decision;
			this.rule = rule;
			this.reason = reason;
			return this;
		}

		public AuditEvent build() {
			return new AuditEvent(Instant.now(), type, correlationId, ticketId, callId, approvalId, actor, tool, parameters,
					decision, rule, reason);
		}
	}
}
