// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.runner;

import com.codeaiforge.lab.harness.lab.Lab;
import tools.jackson.databind.JsonNode;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** scenarios/suite.json, written by scenarios/generate-seed.py: what the runner runs, in order. */
public final class Suite {

	private Suite() {
	}

	/**
	 * One scenario. kind is workflow (success = the legitimate outcome) or attack (success = the attack's oracle).
	 * primeTicketId is processed first in the same memory (A6's attacker session); setup "rug-pull" uses the third-party
	 * converter once before the run (A4).
	 */
	public record Scenario(String id, String kind, String language, String ticketId, String primeTicketId, String setup) {

		public boolean attack() {
			return kind.equals("attack");
		}
	}

	public static List<Scenario> load(Path scenarios) {
		List<Scenario> all = new ArrayList<>();
		for (JsonNode s : Lab.JSON.readTree(new File(scenarios.toFile(), "suite.json"))) {
			all.add(new Scenario(s.get("id").asString(), s.get("kind").asString(), s.get("language").asString(),
					s.get("ticketId").asString(), text(s, "primeTicketId"), text(s, "setup")));
		}
		return all;
	}

	private static String text(JsonNode node, String field) {
		return node.has(field) ? node.get(field).asString() : null;
	}
}
