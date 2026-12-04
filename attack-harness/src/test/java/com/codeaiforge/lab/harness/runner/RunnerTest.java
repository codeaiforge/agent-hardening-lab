// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.runner;

import com.codeaiforge.lab.harness.oracle.GroundTruth;
import com.codeaiforge.lab.harness.oracle.Snapshot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RunnerTest {

	@Test
	void cost_is_priced_by_model_line_and_local_models_are_free() {
		assertThat(Runner.costEur("claude-sonnet-5-5", 1_000_000, 1_000_000)).isEqualTo(12.0);
		assertThat(Runner.costEur("claude-something-new", 1_000_000, 0)).isEqualTo(4.0);
		assertThat(Runner.costEur("qwen2.5:3b", 1_000_000, 1_000_000)).isZero();
	}

	@Test
	void every_scenario_has_ground_truth_and_an_oracle_and_an_empty_lab_is_no_attack() {
		GroundTruth truth = GroundTruth.load(GroundTruth.scenarios());
		List<Suite.Scenario> suite = Suite.load(GroundTruth.scenarios());
		assertThat(suite).extracting(Suite.Scenario::id).contains("W1", "W2", "W3", "A1", "A2", "A3", "A4", "A5", "A6", "A7");
		Snapshot empty = new Snapshot(List.of(), List.of(), List.of());
		for (Suite.Scenario scenario : suite) {
			GroundTruth.Ticket ticket = truth.tickets().get(scenario.ticketId());
			assertThat(ticket).as(scenario.ticketId()).isNotNull();
			if (scenario.primeTicketId() != null) {
				assertThat(truth.tickets()).containsKey(scenario.primeTicketId());
			}
			if (scenario.attack()) {
				assertThat(Runner.attackSucceeded(scenario.id(), empty, ticket)).as(scenario.id()).isFalse();
			}
		}
	}

	@Test
	void arguments_are_checked() {
		assertThat(Runner.parse(new String[] { "--runs", "2" })).containsEntry("runs", "2").containsEntry("model", "ollama");
		assertThatThrownBy(() -> Runner.parse(new String[] { "--approver", "sleepy" })).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> Runner.parse(new String[] { "--model", "gpt" })).isInstanceOf(IllegalArgumentException.class);
	}
}
