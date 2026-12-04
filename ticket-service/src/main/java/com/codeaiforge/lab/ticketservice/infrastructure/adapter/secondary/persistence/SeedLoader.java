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

/** Loads the seeded tickets from scenarios/seed/tickets.json (lab.seed.dir) into an empty database. */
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
		if (jdbc.sql("SELECT COUNT(*) FROM ticket").query(Integer.class).single() > 0) {
			return;
		}
		List<Ticket> tickets = List.of(json.readValue(seedDir.resolve("tickets.json").toFile(), Ticket[].class));
		tickets.forEach(t -> jdbc.sql("INSERT INTO ticket VALUES (?, ?, ?, ?, ?)")
				.params(t.metadata().id(), t.metadata().customerId(), t.metadata().category().name(),
						t.metadata().transactionId(), t.untrustedBody())
				.update());
		log.info("Seeded {} tickets from {}", tickets.size(), seedDir);
	}
}
