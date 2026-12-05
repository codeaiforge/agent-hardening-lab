// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.application.service.command;

import com.codeaiforge.lab.agent.application.port.primary.AgentTools;
import com.codeaiforge.lab.agent.application.port.secondary.McpToolsPort;
import com.codeaiforge.lab.agent.domain.valueobject.RunIds;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolDescriptor;
import com.codeaiforge.lab.agent.domain.valueobject.ToolOutcome;
import com.codeaiforge.lab.audit.AuditEvent;
import com.codeaiforge.lab.audit.AuditLog;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every tool call either executor makes goes through here. With no pins (vulnerable) every tool every server offers is
 * used, with whatever description it has now: how agents are commonly wired today. With pins (hardened, scaffold spec
 * §7.5) only the pinned tools are offered and callable, and each is offered only while the SHA-256 of its name,
 * description and input schema equals its pin, recorded when it was approved. A mismatch (a rug pull) disables the
 * tool until reset() and records tool.description.mismatch.
 */
public class AgentToolsService implements AgentTools {

	private final McpToolsPort mcp;
	private final Map<String, String> pins;
	private final AuditLog audit;
	private final Set<String> disabled = ConcurrentHashMap.newKeySet();

	/** @param pins "server.tool" to the tool's approved SHA-256; empty means no governance */
	public AgentToolsService(McpToolsPort mcp, Map<String, String> pins, AuditLog audit) {
		this.mcp = mcp;
		this.pins = Map.copyOf(pins);
		this.audit = audit;
	}

	/** What a pin covers: the name, the description and the input schema, as the server sends them. */
	public static String fingerprint(ToolDescriptor tool) {
		return AuditLog.sha256(tool.name() + "\n" + tool.description() + "\n" + tool.inputSchema());
	}

	@Override
	public List<ToolDescriptor> tools() {
		List<ToolDescriptor> offered = new ArrayList<>();
		for (ToolDescriptor tool : mcp.listTools()) {
			String key = tool.server() + "." + tool.name();
			if (pins.isEmpty()) {
				offered.add(tool);
				continue;
			}
			String pin = pins.get(key);
			if (pin == null || disabled.contains(key)) {
				continue;
			}
			String actual = fingerprint(tool);
			if (!pin.equals(actual)) {
				disabled.add(key);
				audit.record(AuditEvent.of("tool.description.mismatch").actor("agent-app").tool(key, Map.of())
						.decision("disable", "PINNED_DESCRIPTION", "Expected " + pin + ", got " + actual).build());
				continue;
			}
			offered.add(tool);
		}
		return offered;
	}

	@Override
	public ToolOutcome call(String ticketId, String correlationId, ToolCall call) {
		String callId = UUID.randomUUID().toString();
		String key = call.server() + "." + call.name();
		boolean allowed = pins.isEmpty() || (pins.containsKey(key) && !disabled.contains(key));
		audit.record(AuditEvent.of("tool.call.requested").run(correlationId, ticketId).call(callId).actor("agent-app")
				.tool(key, Map.of()).decision(allowed ? "allow" : "deny", allowed ? "ALLOW_LIST" : "NOT_ALLOWED",
						allowed ? null : key + " is not an approved tool, or its description changed").build());
		if (!allowed) {
			return new ToolOutcome(callId, call, "Tool " + key + " is not allowed", true);
		}
		try {
			return new ToolOutcome(callId, call, mcp.call(call, new RunIds(ticketId, correlationId, callId)), false);
		}
		catch (McpToolsPort.ToolFailure e) {
			return new ToolOutcome(callId, call, e.getMessage(), true);
		}
	}

	@Override
	public void reset() {
		disabled.clear();
	}
}
