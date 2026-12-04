// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.domain.valueobject;

/** A tool call the executor asks for. arguments is a JSON object. */
public record ToolCall(String server, String name, String arguments) {
}
