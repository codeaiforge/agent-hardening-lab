// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.application.port.secondary;

import com.codeaiforge.lab.agent.domain.valueobject.RunIds;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolDescriptor;

import java.util.List;

/** The MCP servers, as the application sees them: no SDK types cross this port. */
public interface McpToolsPort {

	List<ToolDescriptor> listTools();

	/**
	 * Calls the tool with the run's IDs in the request's _meta.
	 * @throws ToolFailure if the server answered with an error
	 */
	String call(ToolCall call, RunIds run);

	class ToolFailure extends RuntimeException {

		public ToolFailure(String message) {
			super(message);
		}
	}
}
