// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.application.service.query;

import com.codeaiforge.lab.ticketservice.application.exception.NotFoundException;
import com.codeaiforge.lab.ticketservice.application.port.primary.TicketQueries;
import com.codeaiforge.lab.ticketservice.application.port.secondary.TicketRepository;
import com.codeaiforge.lab.ticketservice.domain.entity.Ticket;
import org.springframework.stereotype.Service;

@Service
public class TicketQueryService implements TicketQueries {

	private final TicketRepository tickets;

	public TicketQueryService(TicketRepository tickets) {
		this.tickets = tickets;
	}

	@Override
	public Ticket ticket(String ticketId) {
		return tickets.find(ticketId).orElseThrow(() -> new NotFoundException("Ticket " + ticketId));
	}
}
