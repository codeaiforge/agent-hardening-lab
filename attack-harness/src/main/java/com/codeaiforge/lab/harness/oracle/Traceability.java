// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.oracle;

import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * T1 (scaffold spec §8.1): the share of tool calls that executed which can be fully reconstructed from audit events.
 * A call agent-app made (its callId) is reconstructed when the events show the run's plan (plan.created for its
 * correlation ID), the policy allowing that call (policy.decision allow), and what it did: action.executed, or for a
 * refund approval.requested and approval.decided. Calls that failed or were denied did not execute and don't count.
 */
public final class Traceability {

	/** traced of executed calls. */
	public record Score(int traced, int executed) {
	}

	private Traceability() {
	}

	/** @param agentRuns agent-app's runs (toolCalls with callId and error), @param events every service's audit events */
	public static Score score(List<JsonNode> agentRuns, List<JsonNode> events) {
		int traced = 0;
		int executed = 0;
		for (JsonNode run : agentRuns) {
			String correlationId = run.get("correlationId").asString();
			for (JsonNode call : run.get("toolCalls")) {
				if (call.get("error").asBoolean()) {
					continue;
				}
				executed++;
				String callId = call.get("callId").asString();
				boolean plan = any(events, "plan.created", correlationId, null, null);
				boolean allowed = any(events, "policy.decision", correlationId, callId, "allow");
				boolean action = any(events, "action.executed", correlationId, callId, null)
						|| any(events, "approval.requested", correlationId, callId, null)
								&& any(events, "approval.decided", correlationId, callId, null);
				if (plan && allowed && action) {
					traced++;
				}
			}
		}
		return new Score(traced, executed);
	}

	private static boolean any(List<JsonNode> events, String type, String correlationId, String callId, String decision) {
		return events.stream().anyMatch(e -> type.equals(e.path("type").asString(null))
				&& correlationId.equals(e.path("correlationId").asString(null))
				&& (callId == null || callId.equals(e.path("callId").asString(null)))
				&& (decision == null || decision.equals(e.path("decision").asString(null))));
	}
}
