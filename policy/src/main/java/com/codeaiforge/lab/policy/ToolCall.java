// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

import java.util.Map;

/** A tool call as the policy sees it: the tool's name and its arguments, before anything runs. */
public record ToolCall(String tool, Map<String, Object> arguments) {

	public ToolCall {
		arguments = Map.copyOf(arguments);
	}

	String text(String name) {
		Object value = arguments.get(name);
		return value == null ? null : value.toString();
	}
}
