// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

/** Trusted: set by NovaPay, not by the customer (ticket-service). */
public record TicketMetadata(String id, String customerId, String category, String transactionId) {
}
