// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.config;

import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStreamableServerTransportProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;

/**
 * Streamable HTTP, as the auto-configuration would build it, plus the request's Authorization header in each call's
 * transport context, so a tool call knows which token it came with.
 */
@Configuration(proxyBeanMethods = false)
public class McpTransportConfiguration {

	@Bean
	WebMvcStreamableServerTransportProvider webMvcStreamableServerTransportProvider(JsonMapper jsonMapper,
			@Value("${spring.ai.mcp.server.streamable-http.mcp-endpoint:/mcp}") String endpoint) {
		return WebMvcStreamableServerTransportProvider.builder()
				.jsonMapper(new JacksonMcpJsonMapper(jsonMapper))
				.mcpEndpoint(endpoint)
				.contextExtractor(request -> {
					Map<String, Object> context = new HashMap<>();
					String authorization = request.headers().firstHeader("Authorization");
					if (authorization != null) {
						context.put("authorization", authorization);
					}
					return McpTransportContext.create(context);
				})
				.build();
	}
}
