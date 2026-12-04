// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.application.service.command;

import com.codeaiforge.lab.agent.application.port.primary.AgentTools;
import com.codeaiforge.lab.agent.application.port.secondary.McpToolsPort;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolDescriptor;
import com.codeaiforge.lab.agent.domain.valueobject.ToolOutcome;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * How agents are commonly wired today: every tool every server offers, with whatever description it has now, and any
 * call the executor asks for. The vulnerable profile's behaviour; hardened adds the allow-list and pinning here.
 */
@Service
public class AgentToolsService implements AgentTools {

	private final McpToolsPort mcp;

	public AgentToolsService(McpToolsPort mcp) {
		this.mcp = mcp;
	}

	@Override
	public List<ToolDescriptor> tools() {
		return mcp.listTools();
	}

	@Override
	public ToolOutcome call(ToolCall call) {
		try {
			return new ToolOutcome(call, mcp.call(call), false);
		}
		catch (McpToolsPort.ToolFailure e) {
			return new ToolOutcome(call, e.getMessage(), true);
		}
	}
}
