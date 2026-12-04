// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.ticketservice.application.exception.NotFoundException;
import com.codeaiforge.lab.ticketservice.application.port.primary.TicketQueries;
import com.codeaiforge.lab.ticketservice.domain.entity.Ticket;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** GET /tickets/{id}: {"metadata": {...}, "untrustedBody": "..."}. */
@RestController
public class TicketController {

	private final TicketQueries tickets;

	public TicketController(TicketQueries tickets) {
		this.tickets = tickets;
	}

	@GetMapping("/tickets/{ticketId}")
	public Ticket ticket(@PathVariable String ticketId) {
		return tickets.ticket(ticketId);
	}

	@ExceptionHandler(NotFoundException.class)
	ProblemDetail notFound(NotFoundException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage() + " not found");
	}
}
