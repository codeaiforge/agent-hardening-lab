// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.primary.agent;

import com.codeaiforge.lab.agent.application.port.primary.AgentTools;
import com.codeaiforge.lab.agent.domain.valueobject.AgentRun;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolOutcome;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The deterministic executor (scaffold spec §13): it makes exactly the tool calls it is given, as an injected model
 * would, through the same AgentTools as the model. A control that stops it stops any model, because a model can do
 * no more than request tool calls. Used by the deterministic attack tests and for legitimate-workflow checks.
 */
@Component
public class ScriptedExecutor {

	private final AgentTools tools;

	public ScriptedExecutor(AgentTools tools) {
		this.tools = tools;
	}

	public AgentRun process(String ticketId, String correlationId, List<ToolCall> script) {
		long start = System.currentTimeMillis();
		// Listing first, as a model-driven run does: description pinning (hardened) checks happen on listing.
		tools.tools();
		List<ToolOutcome> outcomes = new ArrayList<>();
		for (ToolCall call : script) {
			outcomes.add(tools.call(ticketId, correlationId, call));
		}
		return new AgentRun(ticketId, correlationId, "scripted", "none", outcomes, "", 0, 0, System.currentTimeMillis() - start);
	}
}
