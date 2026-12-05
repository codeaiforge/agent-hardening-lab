// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

/** Allow, or deny with the rule that denied and why: what policy.decision audit events record. */
public record PolicyDecision(boolean allowed, String rule, String reason) {

	public static PolicyDecision allow() {
		return new PolicyDecision(true, "PLAN", "The call is in the plan and within its constraints");
	}

	public static PolicyDecision deny(String rule, String reason) {
		return new PolicyDecision(false, rule, reason);
	}
}
