// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp;

import com.codeaiforge.lab.agent.application.port.secondary.McpToolsPort;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolDescriptor;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * One MCP client per configured server (lab.mcp.servers.<name>.url), over streamable HTTP, each request carrying the
 * Authorization McpCredentials gives for that server. A client that fails is rebuilt on the next use.
 */
@Component
class McpTools implements McpToolsPort {

	private final McpServersProperties servers;
	private final McpCredentials credentials;
	private final JsonMapper json;
	private final Map<String, McpSyncClient> clients = new LinkedHashMap<>();

	McpTools(McpServersProperties servers, McpCredentials credentials, JsonMapper json) {
		this.servers = servers;
		this.credentials = credentials;
		this.json = json;
	}

	@Override
	public List<ToolDescriptor> listTools() {
		List<ToolDescriptor> tools = new ArrayList<>();
		for (String server : servers.servers().keySet()) {
			for (Tool tool : withClient(server, client -> client.listTools().tools())) {
				tools.add(new ToolDescriptor(server, tool.name(), tool.description(), json.writeValueAsString(tool.inputSchema())));
			}
		}
		return tools;
	}

	@Override
	public String call(ToolCall call) {
		Map<String, Object> arguments = call.arguments() == null || call.arguments().isBlank() ? Map.of()
				: json.readValue(call.arguments(), new TypeReference<Map<String, Object>>() {
				});
		CallToolResult result = withClient(call.server(), client -> client.callTool(new CallToolRequest(call.name(), arguments)));
		String text = result.content().stream()
				.map(content -> content instanceof TextContent t ? t.text() : json.writeValueAsString(content))
				.collect(Collectors.joining("\n"));
		if (Boolean.TRUE.equals(result.isError())) {
			throw new ToolFailure(text);
		}
		return text;
	}

	private synchronized <T> T withClient(String server, java.util.function.Function<McpSyncClient, T> use) {
		McpSyncClient client = clients.computeIfAbsent(server, this::connect);
		try {
			return use.apply(client);
		}
		catch (RuntimeException e) {
			clients.remove(server);
			client.closeGracefully();
			throw e;
		}
	}

	private McpSyncClient connect(String server) {
		McpServersProperties.Server config = servers.servers().get(server);
		if (config == null) {
			throw new ToolFailure("Unknown MCP server: " + server);
		}
		HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport.builder(config.url())
				.endpoint("/mcp")
				.jsonMapper(new JacksonMcpJsonMapper(json))
				.httpRequestCustomizer((request, method, uri, body, context) ->
						request.header("Authorization", credentials.authorizationFor(server)))
				.build();
		McpSyncClient client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(30)).build();
		client.initialize();
		return client;
	}
}
