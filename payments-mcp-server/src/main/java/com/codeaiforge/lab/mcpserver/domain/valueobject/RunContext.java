// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

/**
 * Which ticket run a tool call belongs to, as agent-app's code (not the model) sends it in the call's _meta: ticketId,
 * correlationId (one per run) and callId (one per call). actor is the caller's client ID and token jti. Any of them may
 * be null when the caller sent none; the hardened policy then denies the call (NO_PLAN).
 */
public record RunContext(String ticketId, String correlationId, String callId, String actor) {
}
