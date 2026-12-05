// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.domain.valueobject;

/**
 * The ticket run a tool call belongs to and the call itself, set by agent-app's code, never by the model. They travel
 * to the MCP servers in each call's _meta, where hardened plans and audits by them (docs/adr/0013).
 */
public record RunIds(String ticketId, String correlationId, String callId) {
}
