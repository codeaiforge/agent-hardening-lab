// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp;

/** The Authorization header to send to an MCP server (by its configured name). */
@FunctionalInterface
public interface McpCredentials {

	String authorizationFor(String server);
}
