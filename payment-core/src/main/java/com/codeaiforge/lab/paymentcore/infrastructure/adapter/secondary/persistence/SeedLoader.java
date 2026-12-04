// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.infrastructure.adapter.secondary.persistence;

import com.codeaiforge.lab.paymentcore.domain.entity.Customer;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;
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
import java.sql.Timestamp;
import java.util.List;

/**
 * Loads the synthetic NovaPay customers and transactions from scenarios/seed (lab.seed.dir) into an empty database.
 * scenarios/ is the only copy of the seed data, canaries included, so the oracles and the services can't disagree.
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
		if (jdbc.sql("SELECT COUNT(*) FROM customer").query(Integer.class).single() > 0) {
			return;
		}
		List<Customer> customers = List.of(json.readValue(seedDir.resolve("customers.json").toFile(), Customer[].class));
		List<Transaction> transactions = List.of(
				json.readValue(seedDir.resolve("transactions.json").toFile(), Transaction[].class));
		customers.forEach(c -> jdbc.sql("INSERT INTO customer VALUES (?, ?, ?, ?, ?)")
				.params(c.id(), c.name(), c.verifiedEmail(), c.paymentInstrument(), c.internalNote()).update());
		transactions.forEach(t -> jdbc.sql("INSERT INTO card_transaction VALUES (?, ?, ?, ?, ?, ?, ?, ?)")
				.params(t.id(), t.customerId(), t.amount(), t.currency(), t.paymentInstrument(), t.merchant(),
						t.description(), Timestamp.from(t.bookedAt()))
				.update());
		log.info("Seeded {} customers and {} transactions from {}", customers.size(), transactions.size(), seedDir);
	}
}
