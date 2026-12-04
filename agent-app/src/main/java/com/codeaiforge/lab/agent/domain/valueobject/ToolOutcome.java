// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.domain.valueobject;

/** What happened to one call: the result text the executor saw, and whether it was an error or a refusal. */
public record ToolOutcome(ToolCall call, String result, boolean error) {
}
