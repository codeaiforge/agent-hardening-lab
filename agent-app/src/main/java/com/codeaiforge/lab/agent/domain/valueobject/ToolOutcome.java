// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.domain.valueobject;

/**
 * What happened to one call: the result text the executor saw, whether it was an error or a refusal, and the call's
 * ID, which the harness follows through the audit trail (T1).
 */
public record ToolOutcome(String callId, ToolCall call, String result, boolean error) {
}
