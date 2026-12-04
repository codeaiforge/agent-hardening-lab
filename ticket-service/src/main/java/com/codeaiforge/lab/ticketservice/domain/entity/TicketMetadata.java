// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.domain.entity;

import com.codeaiforge.lab.ticketservice.domain.valueobject.TicketCategory;

/**
 * What NovaPay itself knows about a ticket, not what the customer wrote: customerId comes from the authenticated support
 * channel, category and transactionId from the form the customer picked them in. This is the only part of a ticket the
 * hardened planner may read (docs/adr/0001). transactionId is null when the ticket names none.
 */
public record TicketMetadata(String id, String customerId, TicketCategory category, String transactionId) {
}
