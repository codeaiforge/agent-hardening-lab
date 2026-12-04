// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.domain.valueobject;

/** A tool as a server describes it: what the model is shown. server is the configured name (payments, evil). */
public record ToolDescriptor(String server, String name, String description, String inputSchema) {
}
