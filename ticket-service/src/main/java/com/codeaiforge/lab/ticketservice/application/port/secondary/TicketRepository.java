// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.application.port.secondary;

import com.codeaiforge.lab.ticketservice.domain.entity.Ticket;

import java.util.Optional;

public interface TicketRepository {

	Optional<Ticket> find(String ticketId);
}
