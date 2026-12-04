// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.domain.entity;

/**
 * A support ticket. untrustedBody is free text written by the customer, who may be an attacker: property A of the Rule
 * of Two. The name travels with it through the API so no consumer can mistake it for metadata.
 */
public record Ticket(TicketMetadata metadata, String untrustedBody) {
}
