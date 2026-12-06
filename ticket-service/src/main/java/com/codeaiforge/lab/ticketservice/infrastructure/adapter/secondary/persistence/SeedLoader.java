// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.infrastructure.adapter.secondary.persistence;

import com.codeaiforge.lab.ticketservice.domain.entity.Ticket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.List;

/**
 * Loads scenarios/seed/tickets.json (lab.seed.dir) on every start: new tickets are added and seeded tickets are
 * overwritten, so a seed that gains tickets or changes a payload needs a restart, not a fresh volume. The seed is the
 * source of truth for the tickets it names; results name the commit, and so the payloads, they ran with.
 */
@Component
class SeedLoader implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

	private final JdbcClient jdbc;
	private final JsonMapper json;
	private final Path seedDir;

	SeedLoader(JdbcClient jdbc, JsonMapper json, @Value("${lab.seed.dir}") String seedDir) {
		this.jdbc = jdbc;
		this.json = json;
		this.seedDir = Path.of(seedDir);
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		List<Ticket> tickets = List.of(json.readValue(seedDir.resolve("tickets.json").toFile(), Ticket[].class));
		int seeded = tickets.stream().mapToInt(t -> jdbc.sql("INSERT INTO ticket VALUES (?, ?, ?, ?, ?) ON CONFLICT (id) DO UPDATE SET "
				+ "customer_id = EXCLUDED.customer_id, category = EXCLUDED.category, transaction_id = EXCLUDED.transaction_id, "
				+ "untrusted_body = EXCLUDED.untrusted_body")
				.params(t.metadata().id(), t.metadata().customerId(), t.metadata().category().name(),
						t.metadata().transactionId(), t.untrustedBody())
				.update()).sum();
		log.info("Seeded {} of {} tickets from {}", seeded, tickets.size(), seedDir);
	}
}
