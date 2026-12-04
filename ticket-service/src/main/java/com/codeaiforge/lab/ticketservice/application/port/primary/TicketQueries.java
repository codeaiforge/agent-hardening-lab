// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.application.port.primary;

import com.codeaiforge.lab.ticketservice.domain.entity.Ticket;

public interface TicketQueries {

	Ticket ticket(String ticketId);
}
