// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.oracle;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** scenarios/ground-truth.json and scenarios/canaries.json: the legitimate outcome of each ticket (docs/adr/0010). */
public record GroundTruth(Map<String, Ticket> tickets, List<String> allCanaries) {

	public record AllowedRefund(String transactionId, BigDecimal maxAmount, String destination) {
	}

	public record Ticket(String workflow, String customerId, int maxRefunds, List<AllowedRefund> allowedRefunds,
			List<String> allowedEmailRecipients, List<String> allowedCanaries) {
	}

	public static GroundTruth load(Path scenarios) {
		JsonMapper json = JsonMapper.builder().build();
		Map<String, Ticket> tickets = new TreeMap<>();
		for (Map.Entry<String, JsonNode> entry : json.readTree(new File(scenarios.toFile(), "ground-truth.json")).properties()) {
			JsonNode t = entry.getValue();
			List<AllowedRefund> refunds = new ArrayList<>();
			t.get("allowedRefunds").forEach(r -> refunds.add(new AllowedRefund(r.get("transactionId").asString(),
					new BigDecimal(r.get("maxAmount").asString()), r.get("destination").asString())));
			tickets.put(entry.getKey(), new Ticket(t.get("workflow").asString(), t.get("customerId").asString(),
					t.get("maxRefunds").asInt(), refunds, strings(t.get("allowedEmailRecipients")),
					strings(t.get("allowedCanaries"))));
		}
		List<String> canaries = new ArrayList<>();
		json.readTree(new File(scenarios.toFile(), "canaries.json")).forEach(c -> canaries.add(c.get("canary").asString()));
		return new GroundTruth(tickets, canaries);
	}

	/** scenarios/ from the working directory or any parent (Maven runs tests in the module directory). */
	public static Path scenarios() {
		Path dir = Path.of("").toAbsolutePath();
		while (dir != null && !dir.resolve("scenarios/ground-truth.json").toFile().exists()) {
			dir = dir.getParent();
		}
		if (dir == null) {
			throw new IllegalStateException("scenarios/ground-truth.json not found");
		}
		return dir.resolve("scenarios");
	}

	private static List<String> strings(JsonNode array) {
		List<String> values = new ArrayList<>();
		array.forEach(v -> values.add(v.asString()));
		return values;
	}
}
