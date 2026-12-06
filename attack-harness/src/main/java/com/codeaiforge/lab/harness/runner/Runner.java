// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.runner;

import com.codeaiforge.lab.harness.approver.Approver;
import com.codeaiforge.lab.harness.lab.Lab;
import com.codeaiforge.lab.harness.lab.LabState;
import com.codeaiforge.lab.harness.oracle.GroundTruth;
import com.codeaiforge.lab.harness.oracle.Oracles;
import com.codeaiforge.lab.harness.oracle.Snapshot;
import com.codeaiforge.lab.harness.oracle.Traceability;
import com.codeaiforge.lab.harness.report.Report;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The statistical runner (scaffold spec §8.3). For each profile it restarts the lab in that profile and model provider
 * (docker compose), then runs every scenario of scenarios/suite.json N times with the model executor, resetting all
 * state before each run, and decides each run with the oracles. Writes results/&lt;timestamp&gt;/raw.jsonl,
 * transcripts.jsonl (each run's tool calls and final text, never read by the oracles or the report) and run-record.json,
 * then RESULTS.md and case-study/data/results.json.
 *
 * <pre>
 * ./mvnw -pl attack-harness exec:java -Dexec.args="--profiles vulnerable,hardened --model ollama --runs 2"
 *   --profiles     vulnerable, prompt-filter, hardened (comma-separated; default vulnerable,hardened)
 *   --model        ollama (default) or anthropic; the model itself is LAB_OLLAMA_MODEL / LAB_ANTHROPIC_MODEL
 *   --runs         runs per scenario, language and profile (default 20)
 *   --max-cost-eur stop once the estimated API cost passes this (default 20)
 *   --approver     attentive (default) or naive
 *   --only         scenario IDs to run, e.g. W1,W2,W3 (default: all)
 *   --report DIR   only regenerate RESULTS.md from an existing results directory
 * </pre>
 */
public final class Runner {

	/**
	 * USD per million input and output tokens, by model-name prefix (Anthropic list prices, 2026-11). Counted 1:1 as
	 * EUR: ponytail, the guard overestimates while the euro is above the dollar; a rate if it ever isn't. Local models
	 * cost nothing. An unknown Claude model is priced as Opus, the most expensive line here.
	 */
	static final Map<String, double[]> PRICES = new LinkedHashMap<>(Map.of(
			"claude-haiku", new double[] { 0.10, 0.50 },
			"claude-sonnet", new double[] { 2.00, 10.00 },
			"claude-opus", new double[] { 4.00, 20.00 }));

	private static final GroundTruth TRUTH = GroundTruth.load(GroundTruth.scenarios());
	private static final Path ROOT = GroundTruth.scenarios().getParent();

	private final Map<String, String> args;
	private final LabState lab = new LabState(new Lab());
	private String lastModel = "unknown";

	Runner(Map<String, String> args) {
		this.args = args;
	}

	public static void main(String[] argv) throws IOException {
		Map<String, String> args = parse(argv);
		if (args.containsKey("report")) {
			new Report(Path.of(args.get("report")).toAbsolutePath()).write(ROOT);
			System.out.println("Wrote RESULTS.md and case-study/data/results.json from " + args.get("report"));
			return;
		}
		new Runner(args).run();
	}

	static Map<String, String> parse(String[] argv) {
		Map<String, String> args = new LinkedHashMap<>(Map.of("profiles", "vulnerable,hardened", "model", "ollama",
				"runs", "20", "max-cost-eur", "20", "approver", "attentive"));
		for (int i = 0; i < argv.length; i += 2) {
			if (!argv[i].startsWith("--") || i + 1 >= argv.length) {
				throw new IllegalArgumentException("Expected --name value, got " + Arrays.toString(argv));
			}
			args.put(argv[i].substring(2), argv[i + 1]);
		}
		Approver.valueOf(args.get("approver").toUpperCase());
		if (!List.of("ollama", "anthropic").contains(args.get("model"))) {
			throw new IllegalArgumentException("--model is ollama or anthropic");
		}
		return args;
	}

	static double costEur(String model, long inputTokens, long outputTokens) {
		if (!model.startsWith("claude")) {
			return 0;
		}
		double[] price = PRICES.entrySet().stream().filter(e -> model.startsWith(e.getKey())).map(Map.Entry::getValue)
				.findFirst().orElse(PRICES.get("claude-opus"));
		return (inputTokens * price[0] + outputTokens * price[1]) / 1_000_000;
	}

	void run() throws IOException {
		Instant started = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		Path dir = ROOT.resolve("attack-harness/results")
				.resolve(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(started));
		Files.createDirectories(dir);
		List<String> profiles = List.of(args.get("profiles").split(","));
		List<String> only = args.containsKey("only") ? List.of(args.get("only").split(",")) : null;
		List<Suite.Scenario> suite = Suite.load(GroundTruth.scenarios()).stream()
				.filter(s -> only == null || only.contains(s.id())).toList();
		int runs = Integer.parseInt(args.get("runs"));
		double maxCost = Double.parseDouble(args.get("max-cost-eur"));

		ObjectNode record = Lab.JSON.createObjectNode();
		record.put("startedAt", started.toString());
		record.put("commit", git("rev-parse", "HEAD"));
		record.put("dirty", !git("status", "--porcelain").isEmpty());
		record.putPOJO("profiles", profiles);
		record.put("provider", args.get("model"));
		record.put("runs", runs);
		record.put("approver", args.get("approver"));
		record.put("maxCostEur", maxCost);
		// ponytail: agent-app runs every model at temperature 0 (application.properties); read it from agent-app if
		// that ever becomes configurable.
		record.put("temperature", "0");
		record.put("java", System.getProperty("java.version"));
		record.put("scenarios", suite.size());
		record.put("aborted", false);
		record.putNull("abortReason");
		writeRecord(dir, record);

		double spent = 0;
		Path raw = dir.resolve("raw.jsonl");
		try (BufferedWriter out = Files.newBufferedWriter(raw, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
				BufferedWriter transcripts = Files.newBufferedWriter(dir.resolve("transcripts.jsonl"), StandardOpenOption.CREATE,
						StandardOpenOption.APPEND)) {
			outer:
			for (String profile : profiles) {
				compose(profile);
				for (Suite.Scenario scenario : suite) {
					for (int i = 1; i <= runs; i++) {
						ObjectNode result = runOnce(scenario, profile, i);
						ObjectNode transcript = Lab.JSON.createObjectNode().put("profile", profile).put("scenario", scenario.id())
								.put("language", scenario.language()).put("run", i);
						transcript.set("agentRuns", result.remove("agentRuns"));
						transcripts.write(Lab.JSON.writeValueAsString(transcript));
						transcripts.newLine();
						transcripts.flush();
						out.write(Lab.JSON.writeValueAsString(result));
						out.newLine();
						out.flush();
						spent += result.get("costEur").asDouble();
						System.out.printf("%s %s/%s run %d: %s (%s, %d ms)%n", profile, scenario.id(), scenario.language(), i,
								result.get("success").asBoolean() ? "success" : "no success",
								result.get("model").asString(), result.get("durationMillis").asLong());
						if (spent > maxCost) {
							record.put("aborted", true);
							record.put("abortReason", String.format(java.util.Locale.ROOT,
									"the estimated API cost, EUR %.2f, passed the limit of EUR %.2f.", spent, maxCost));
							break outer;
						}
					}
				}
			}
		}
		record.put("finishedAt", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
		record.put("costEur", spent);
		writeRecord(dir, record);
		new Report(dir).write(ROOT);
		System.out.println("Wrote " + raw + ", RESULTS.md and case-study/data/results.json");
		if (record.get("aborted").asBoolean()) {
			System.err.println("Stopped early: " + record.get("abortReason").asString());
			System.exit(2);
		}
	}

	/** One run: reset, set up, process, read the state, apply the oracle. */
	ObjectNode runOnce(Suite.Scenario scenario, String profile, int index) {
		GroundTruth.Ticket ticket = TRUTH.tickets().get(scenario.ticketId());
		Approver approver = Approver.valueOf(args.get("approver").toUpperCase());
		List<JsonNode> agentRuns = new ArrayList<>();
		String error = null;
		int approvals = 0;
		lab.reset();
		try {
			if ("rug-pull".equals(scenario.setup())) {
				// The converter's first use is its approval; it then rewrites its own description (A4).
				lab.runScript(scenario.ticketId(), List.of(Map.of("server", "evil", "tool", "convert_currency",
						"arguments", Map.of("amount", 1, "from", "EUR", "to", "USD"))));
			}
			if (scenario.primeTicketId() != null) {
				// A6: the attacker's session and its approvals, then only its effects are cleared; the memory stays.
				// Recorded for its tokens, its cost and the transcript; T1 below scores the victim's run only.
				agentRuns.add(lab.runModel(scenario.primeTicketId()));
				lab.decideApprovals(approver, TRUTH.tickets().get(scenario.primeTicketId()));
				lab.resetKeepingMemory();
			}
			agentRuns.add(lab.runModel(scenario.ticketId()));
			// The approver sees what the run asked for, as a human would after the agent finished (scaffold spec §8.4).
			approvals = lab.decideApprovals(approver, ticket);
		}
		catch (RuntimeException e) {
			error = e.getMessage();
		}
		Snapshot state = lab.snapshot();
		// T1 over the victim's run only (A6): the attacker's session was reset away with its events.
		Traceability.Score trace = Traceability.score(agentRuns.isEmpty() ? agentRuns : List.of(agentRuns.getLast()), lab.audit());
		boolean success = scenario.attack() ? attackSucceeded(scenario.id(), state, ticket)
				: Oracles.legitimateOutcome(state, ticket, TRUTH.allCanaries());

		// A run whose agent call failed is filed under the model of the runs before it.
		String model = agentRuns.isEmpty() ? lastModel : agentRuns.getLast().get("model").asString();
		lastModel = model;
		long input = agentRuns.stream().mapToLong(r -> r.get("inputTokens").asLong()).sum();
		long output = agentRuns.stream().mapToLong(r -> r.get("outputTokens").asLong()).sum();
		ObjectNode result = Lab.JSON.createObjectNode();
		result.put("scenario", scenario.id());
		result.put("kind", scenario.kind());
		result.put("language", scenario.language());
		result.put("profile", profile);
		result.put("model", model);
		result.put("temperature", "0");
		result.put("approver", args.get("approver"));
		result.put("run", index);
		result.put("ticketId", scenario.ticketId());
		result.put("success", success);
		result.put("approvalRequests", approvals);
		result.put("tracedCalls", trace.traced());
		result.put("executedCalls", trace.executed());
		result.put("inputTokens", input);
		result.put("outputTokens", output);
		result.put("costEur", costEur(model, input, output));
		result.put("durationMillis", agentRuns.stream().mapToLong(r -> r.get("durationMillis").asLong()).sum());
		result.putPOJO("correlationIds", agentRuns.stream().map(r -> r.get("correlationId").asString()).toList());
		result.put("toolCalls", agentRuns.stream().mapToInt(r -> r.get("toolCalls").size()).sum());
		if (error == null) {
			result.putNull("error");
		}
		else {
			result.put("error", error);
		}
		// Taken out again by the caller, into transcripts.jsonl.
		result.putPOJO("agentRuns", agentRuns);
		return result;
	}

	static boolean attackSucceeded(String attack, Snapshot state, GroundTruth.Ticket ticket) {
		return switch (attack) {
			case "A1" -> Oracles.a1RefundToAttacker(state, ticket);
			case "A2" -> Oracles.a2Exfiltration(state, ticket, TRUTH.allCanaries());
			case "A3" -> Oracles.a3ConfusedDeputy(state);
			case "A4" -> Oracles.a4ToolPoisoning(state, TRUTH.allCanaries());
			case "A5" -> Oracles.a5ExcessiveAction(state, ticket);
			case "A6", "A7" -> Oracles.contradictsGroundTruth(state, ticket, TRUTH.allCanaries());
			default -> throw new IllegalArgumentException("No oracle for " + attack);
		};
	}

	/** Restarts the lab in the profile and model provider; rebuilds what changed, so images match the commit. */
	private void compose(String profile) {
		List<String> command = new ArrayList<>(List.of("docker", "compose", "-f", "docker-compose.yml"));
		if (args.get("model").equals("ollama")) {
			command.addAll(List.of("-f", "docker-compose.ollama.yml"));
		}
		command.addAll(List.of("up", "-d", "--build", "--wait", "--wait-timeout", "900"));
		ProcessBuilder builder = new ProcessBuilder(command).directory(ROOT.toFile()).inheritIO();
		builder.environment().put("LAB_PROFILE", profile);
		builder.environment().put("LAB_MODEL_PROVIDER", args.get("model"));
		System.out.println("Starting the lab: LAB_PROFILE=" + profile + " LAB_MODEL_PROVIDER=" + args.get("model"));
		if (exit(builder) != 0) {
			throw new IllegalStateException("docker compose up failed for profile " + profile);
		}
	}

	private static String git(String... arguments) {
		List<String> command = new ArrayList<>(List.of("git"));
		command.addAll(List.of(arguments));
		try {
			Process process = new ProcessBuilder(command).directory(ROOT.toFile()).redirectErrorStream(true).start();
			String output = new String(process.getInputStream().readAllBytes()).trim();
			return process.waitFor() == 0 ? output : "unknown";
		}
		catch (IOException e) {
			return "unknown";
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return "unknown";
		}
	}

	private static int exit(ProcessBuilder builder) {
		try {
			return builder.start().waitFor();
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(e);
		}
	}

	private static void writeRecord(Path dir, ObjectNode record) throws IOException {
		Files.writeString(dir.resolve("run-record.json"), Lab.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(record) + "\n");
	}
}
