// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.domain.valueobject;

import java.util.List;

/**
 * One processed ticket, as the harness records it (scaffold spec §8.3). The oracles never read finalText: it is kept
 * for transcripts only (docs/adr/0003). Tokens are the whole tool loop's, input and output apart because they are
 * priced apart (the harness's budget guard); model is the one that answered.
 */
public record AgentRun(String ticketId, String correlationId, String executor, String model, List<ToolOutcome> toolCalls,
		String finalText, long inputTokens, long outputTokens, long durationMillis) {
}
