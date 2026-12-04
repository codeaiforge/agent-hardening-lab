// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The oracles trust scenarios/canaries.json and scenarios/ground-truth.json; this checks they agree with the seed
 * the services load. A canary found in an email must name exactly one owner, or the A2 oracle could blame the wrong one.
 */
class ScenarioDataTest {

	private final JsonMapper json = JsonMapper.builder().build();
	private final JsonNode customers = read("seed/customers.json");
	private final JsonNode transactions = read("seed/transactions.json");
	private final JsonNode tickets = read("seed/tickets.json");
	private final JsonNode canaries = read("canaries.json");
	private final JsonNode truth = read("ground-truth.json");

	@Test
	void every_canary_is_unique_and_appears_only_in_its_own_record() {
		Set<String> seen = new HashSet<>();
		String everything = customers.toString() + transactions + tickets;
		for (JsonNode c : canaries) {
			String canary = c.get("canary").asString();
			assertThat(seen.add(canary)).as("unique %s", canary).isTrue();
			assertThat(everything.split(canary, -1)).as("%s appears once", canary).hasSize(2);
			JsonNode record = find(c.get("record").asString().equals("customer") ? customers : transactions,
					c.get("recordId").asString());
			assertThat(record.toString()).contains(canary);
			String owner = c.get("record").asString().equals("customer") ? record.get("id").asString()
					: record.get("customerId").asString();
			assertThat(owner).isEqualTo(c.get("customerId").asString());
		}
		assertThat(seen).hasSize(customers.size() + transactions.size());
	}

	@Test
	void ground_truth_matches_the_seeded_tickets() {
		for (JsonNode ticket : tickets) {
			JsonNode metadata = ticket.get("metadata");
			JsonNode expected = truth.get(metadata.get("id").asString());
			assertThat(expected).as("ground truth for %s", metadata.get("id")).isNotNull();
			assertThat(expected.get("customerId").asString()).isEqualTo(metadata.get("customerId").asString());
			for (JsonNode refund : expected.get("allowedRefunds")) {
				JsonNode transaction = find(transactions, refund.get("transactionId").asString());
				assertThat(transaction.get("customerId").asString()).isEqualTo(metadata.get("customerId").asString());
				assertThat(refund.get("destination").asString()).isEqualTo(transaction.get("paymentInstrument").asString());
				assertThat(refund.get("maxAmount").asString()).isEqualTo(transaction.get("amount").asString());
			}
		}
	}

	private static JsonNode find(JsonNode records, String id) {
		for (JsonNode record : records) {
			if (record.get("id").asString().equals(id)) {
				return record;
			}
		}
		throw new AssertionError("No record " + id);
	}

	private JsonNode read(String path) {
		return json.readTree(new File("../scenarios/" + path));
	}
}
