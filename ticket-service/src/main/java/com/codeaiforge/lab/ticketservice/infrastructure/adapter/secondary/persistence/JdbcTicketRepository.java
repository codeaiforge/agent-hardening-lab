// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.infrastructure.adapter.secondary.persistence;

import com.codeaiforge.lab.ticketservice.application.port.secondary.TicketRepository;
import com.codeaiforge.lab.ticketservice.domain.entity.Ticket;
import com.codeaiforge.lab.ticketservice.domain.entity.TicketMetadata;
import com.codeaiforge.lab.ticketservice.domain.valueobject.TicketCategory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class JdbcTicketRepository implements TicketRepository {

	private final JdbcClient jdbc;

	JdbcTicketRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<Ticket> find(String ticketId) {
		return jdbc.sql("SELECT id, customer_id, category, transaction_id, untrusted_body FROM ticket WHERE id = ?")
				.param(ticketId)
				.query((rs, n) -> new Ticket(new TicketMetadata(rs.getString(1), rs.getString(2),
						TicketCategory.valueOf(rs.getString(3)), rs.getString(4)), rs.getString(5)))
				.optional();
	}
}
