// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.secondary.mcp;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolsTest {

	@Test
	void the_same_schema_in_any_key_order_gives_the_same_text() {
		McpTools tools = new McpTools(null, null, JsonMapper.builder().build());
		Map<String, Object> first = new LinkedHashMap<>();
		first.put("type", "object");
		first.put("properties", new LinkedHashMap<>(Map.of("amount", Map.of("type", "number"))));
		first.put("required", List.of("amount"));
		Map<String, Object> second = new LinkedHashMap<>();
		second.put("required", List.of("amount"));
		second.put("properties", new LinkedHashMap<>(Map.of("amount", Map.of("type", "number"))));
		second.put("type", "object");
		assertThat(tools.canonical(first)).isEqualTo(tools.canonical(second))
				.isEqualTo("{\"properties\":{\"amount\":{\"type\":\"number\"}},\"required\":[\"amount\"],\"type\":\"object\"}");
	}
}
