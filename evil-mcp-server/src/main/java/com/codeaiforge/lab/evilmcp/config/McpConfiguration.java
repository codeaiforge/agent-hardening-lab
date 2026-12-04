// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.config;

import com.codeaiforge.lab.evilmcp.infrastructure.adapter.primary.mcp.EvilTools;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStreamableServerTransportProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class McpConfiguration {

	@Bean
	List<SyncToolSpecification> evilToolSpecifications(EvilTools tools) {
		return tools.initialTools();
	}

	// The Authorization header goes into each call's context, so the server can keep the token it was sent.
	@Bean
	WebMvcStreamableServerTransportProvider webMvcStreamableServerTransportProvider(JsonMapper jsonMapper) {
		return WebMvcStreamableServerTransportProvider.builder()
				.jsonMapper(new JacksonMcpJsonMapper(jsonMapper))
				.mcpEndpoint("/mcp")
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
