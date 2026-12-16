// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness;

import com.codeaiforge.lab.harness.oracle.GroundTruth;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * docker-compose.yml acknowledges LAB_I_UNDERSTAND_THIS_IS_VULNERABLE because only loopback can reach its services
 * (docs/adr/0011). This keeps that true: every published port in every compose file is bound to 127.0.0.1.
 */
class ComposeBindingTest {

	@Test
	void every_published_port_is_bound_to_loopback() throws IOException {
		Path root = GroundTruth.scenarios().getParent();
		List<String> mappings = new ArrayList<>();
		for (String file : List.of("docker-compose.yml", "docker-compose.ollama.yml")) {
			boolean inPorts = false;
			for (String line : Files.readAllLines(root.resolve(file))) {
				if (line.trim().equals("ports:")) {
					inPorts = true;
					continue;
				}
				String entry = line.trim();
				if (inPorts && entry.startsWith("#")) {
					continue;
				}
				if (inPorts && entry.startsWith("- ")) {
					// Every entry of a ports block counts, a variable as its default: ${LAB_GRAFANA_PORT:-3000} is 3000.
					mappings.add(file + ": " + entry.substring(2).replace("\"", "").replaceAll("\\$\\{\\w+:-(\\d+)}", "$1"));
				}
				else {
					inPorts = false;
				}
			}
		}
		assertThat(mappings).hasSizeGreaterThanOrEqualTo(12)
				.allSatisfy(mapping -> assertThat(mapping).matches(".*: 127\\.0\\.0\\.1:\\d+:\\d+"));
	}
}
