// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp;

import com.codeaiforge.lab.agent.application.port.secondary.McpToolsPort;
import com.codeaiforge.lab.agent.domain.valueobject.RunIds;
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

	// The _meta keys payments-mcp-server reads (SupportMcpTools.META_*).
	static final String META_TICKET = "com.codeaiforge.lab/ticketId";
	static final String META_CORRELATION = "com.codeaiforge.lab/correlationId";
	static final String META_CALL = "com.codeaiforge.lab/callId";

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
			for (Tool tool : listWithClient(server, client -> client.listTools().tools())) {
				tools.add(new ToolDescriptor(server, tool.name(), tool.description(), canonical(tool.inputSchema())));
			}
		}
		return tools;
	}

	/**
	 * The schema as JSON with every object's keys sorted: the same schema always gives the same text, whatever order the
	 * server's maps iterate in (Java's Map.of changes order between runs), so a pinned hash changes only with content.
	 */
	String canonical(Object schema) {
		return json.writeValueAsString(sorted(json.convertValue(schema, Object.class)));
	}

	private static Object sorted(Object value) {
		if (value instanceof Map<?, ?> map) {
			Map<String, Object> ordered = new java.util.TreeMap<>();
			map.forEach((k, v) -> ordered.put(String.valueOf(k), sorted(v)));
			return ordered;
		}
		if (value instanceof List<?> list) {
			return list.stream().map(McpTools::sorted).toList();
		}
		return value;
	}

	@Override
	public String call(ToolCall call, RunIds run) {
		Map<String, Object> arguments = call.arguments() == null || call.arguments().isBlank() ? Map.of()
				: json.readValue(call.arguments(), new TypeReference<Map<String, Object>>() {
				});
		CallToolResult result = withClient(call.server(), client -> client.callTool(new CallToolRequest(call.name(), arguments,
				Map.of(META_TICKET, run.ticketId(), META_CORRELATION, run.correlationId(), META_CALL, run.callId()))));
		String text = result.content().stream()
				.map(content -> content instanceof TextContent t ? t.text() : json.writeValueAsString(content))
				.collect(Collectors.joining("\n"));
		if (Boolean.TRUE.equals(result.isError())) {
			throw new ToolFailure(text);
		}
		return text;
	}

	/**
	 * Lists with the server's client; a client whose session the server no longer knows (the server restarted) fails,
	 * is rebuilt, and the listing is tried again, once. Only listing is retried: a tool call might have run before it
	 * failed. Every run lists first, so a stale session is healed before any call.
	 */
	private synchronized <T> T listWithClient(String server, java.util.function.Function<McpSyncClient, T> list) {
		try {
			return withClient(server, list);
		}
		catch (ToolFailure e) {
			throw e;
		}
		catch (RuntimeException e) {
			return withClient(server, list);
		}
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
