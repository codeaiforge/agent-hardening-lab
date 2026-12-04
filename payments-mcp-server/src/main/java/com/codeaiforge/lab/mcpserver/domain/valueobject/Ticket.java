// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

/** untrustedBody is the customer's own text and may be an attack. */
public record Ticket(TicketMetadata metadata, String untrustedBody) {
}
