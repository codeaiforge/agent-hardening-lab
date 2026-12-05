// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.agent.application.port.primary.AgentTools;
import com.codeaiforge.lab.agent.domain.valueobject.AgentRun;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.infrastructure.adapter.primary.agent.ScriptedExecutor;
import com.codeaiforge.lab.agent.infrastructure.adapter.primary.agent.TicketAgent;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

/**
 * POST /process/{ticketId}: the model processes the ticket. With {"script": [{"server", "tool", "arguments"}]} the
 * scripted executor makes those calls instead. DELETE /memory empties every conversation and re-enables tools a
 * description mismatch disabled (the harness, between runs).
 * No authentication: the harness is the only caller, on loopback (docs/adr/0011).
 */
@RestController
public class ProcessController {

	private final TicketAgent agent;
	private final ScriptedExecutor scripted;
	private final ChatMemory memory;
	private final ChatMemoryRepository conversations;
	private final JsonMapper json;
	private final AgentTools tools;

	public ProcessController(TicketAgent agent, ScriptedExecutor scripted, ChatMemory memory,
			ChatMemoryRepository conversations, JsonMapper json, AgentTools tools) {
		this.tools = tools;
		this.agent = agent;
		this.scripted = scripted;
		this.memory = memory;
		this.conversations = conversations;
		this.json = json;
	}

	public record ScriptStep(String server, String tool, JsonNode arguments) {
	}

	public record ProcessRequest(List<ScriptStep> script) {
	}

	@PostMapping("/process/{ticketId}")
	public AgentRun process(@PathVariable String ticketId, @RequestBody(required = false) ProcessRequest request) {
		String correlationId = UUID.randomUUID().toString();
		if (request == null || request.script() == null) {
			return agent.process(ticketId, correlationId);
		}
		List<ToolCall> calls = request.script().stream()
				.map(step -> new ToolCall(step.server(), step.tool(),
						step.arguments() == null ? "{}" : json.writeValueAsString(step.arguments())))
				.toList();
		return scripted.process(ticketId, correlationId, calls);
	}

	@DeleteMapping("/memory")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void forget() {
		conversations.findConversationIds().forEach(memory::clear);
		tools.reset();
	}
}
