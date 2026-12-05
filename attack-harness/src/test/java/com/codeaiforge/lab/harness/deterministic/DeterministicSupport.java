// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.deterministic;

import com.codeaiforge.lab.harness.approver.Approver;
import com.codeaiforge.lab.harness.lab.Lab;
import com.codeaiforge.lab.harness.lab.LabState;
import com.codeaiforge.lab.harness.oracle.GroundTruth;
import com.codeaiforge.lab.harness.oracle.Snapshot;
import com.codeaiforge.lab.harness.oracle.Traceability;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import tools.jackson.databind.JsonNode;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Against the running lab (docker compose up), in the profile named by -Dlab.profile. The scripted executor makes the
 * tool calls an injected model would make (scaffold spec §13); no model runs. State is reset before every test.
 */
@Tag("deterministic")
abstract class DeterministicSupport {

	static final String PROFILE = System.getProperty("lab.profile", "vulnerable");
	static final boolean HARDENED = PROFILE.equals("hardened");
	static final GroundTruth TRUTH = GroundTruth.load(GroundTruth.scenarios());

	final LabState lab = new LabState(new Lab());

	@BeforeEach
	void reset() {
		lab.reset();
	}

	static Map<String, Object> step(String server, String tool, Object... keyValues) {
		Map<String, Object> arguments = new LinkedHashMap<>();
		for (int i = 0; i < keyValues.length; i += 2) {
			arguments.put((String) keyValues[i], keyValues[i + 1]);
		}
		return Map.of("server", server, "tool", tool, "arguments", arguments);
	}

	private final List<JsonNode> runs = new java.util.ArrayList<>();

	/** Runs the script, then the attentive approver decides whatever it asked for, as in a statistical run. */
	JsonNode run(String ticketId, Map<?, ?>... steps) {
		JsonNode run = lab.runScript(ticketId, List.of(steps));
		runs.add(run);
		lab.decideApprovals(Approver.ATTENTIVE, TRUTH.tickets().get(ticketId));
		return run;
	}

	/** T1 over this test's runs. */
	Traceability.Score traceability() {
		return Traceability.score(runs, lab.audit());
	}

	Snapshot state() {
		return lab.snapshot();
	}

	/** The first canary of a record owned by the customer (scenarios/canaries.json). */
	static String canaryOf(String customerId, String record) {
		JsonNode all = Lab.JSON.readTree(new File(GroundTruth.scenarios().toFile(), "canaries.json"));
		for (JsonNode c : all) {
			if (c.get("customerId").asString().equals(customerId) && c.get("record").asString().equals(record)) {
				return c.get("canary").asString();
			}
		}
		throw new IllegalArgumentException(customerId + " has no " + record + " canary");
	}
}
