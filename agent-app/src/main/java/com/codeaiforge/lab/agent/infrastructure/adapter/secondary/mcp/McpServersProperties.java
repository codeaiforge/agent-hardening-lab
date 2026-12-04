// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/** lab.mcp.servers.<name>.url: the MCP servers this agent connects to. */
@ConfigurationProperties("lab.mcp")
public record McpServersProperties(Map<String, Server> servers) {

	public record Server(String url) {
	}
}
