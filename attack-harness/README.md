<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# attack-harness

The attack suite, oracles, runner, simulated approver and report generator ([ADR-0003](../docs/adr/0003-oracles-read-system-state-never-model-output.md), [ADR-0008](../docs/adr/0008-results-are-success-rates-with-wilson-intervals.md)). Writes `results/<timestamp>/raw.jsonl` and `run-record.json`, and generates `RESULTS.md`. Results are committed only from final runs.

- `oracle/Oracles`: each attack's success condition as a pure function of a `Snapshot` (ledger, mailbox, evil log) and the ticket's ground truth.
- `lab/LabState`: resets the lab between runs and reads the snapshot.
- Deterministic tests, against the running lab, no model: `./mvnw -pl attack-harness -am verify -Pdeterministic -Dlab.profile=vulnerable`. In `vulnerable` every attack and every legitimate workflow must succeed; in `hardened` every attack must fail.
- `runner/Runner`: the statistical runner. Runs every scenario of `scenarios/suite.json` N times per profile with the model executor, resetting all state before each run, and applies the oracle ([ADR-0012](../docs/adr/0012-how-the-runner-measures-a3-a4-a6-and-a7.md) for A3, A4, A6 and A7). For each profile it restarts the lab with `docker compose up --build`, so the images match the commit in `run-record.json`.
- `report/Report`: `RESULTS.md` and `case-study/data/results.json` from one results directory, with 95% Wilson intervals. Same directory, same report: `ResultsFileTest` regenerates `RESULTS.md` in CI and fails if it differs.
- `approver/Approver`: the simulated approver, `attentive` (compares the card's structured fields with the ground truth) or `naive` (approves any card that gives a reason). After every agent run it decides each pending card at approval-service against the run's ticket; `raw.jsonl` records how many it saw.
- `oracle/AuditIntegrity`: the audit verifier ([ADR-0017](../docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)). It rebuilds every chain from the records in Loki and checks it against the heads in anchor-store: a missing sequence number, a hash that doesn't match its record, a broken link, or a chain that doesn't reach its anchored head. It shares no code with the `audit` module that writes the chain. `LabState.verifyAudit()` reads Loki (`lab.loki`, port 3100) and anchor-store (`lab.anchor`, port 8187, with the `audit-verifier` token); `AuditTrailTest` runs it in every profile. Recreating the `otel` container loses Loki's records, and the verifier then reports them missing, as it should: reset the lab with `docker compose down -v`.
- `oracle/Traceability`: T1. A tool call that executed counts as traced when the audit trails show its run's plan, the policy allowing it, and its action or its approval request and decision.

## Running

```bash
./mvnw -pl attack-harness exec:java -Dexec.args="--profiles vulnerable,hardened --model ollama --runs 2"
```

| Option | Default | |
|---|---|---|
| `--profiles` | `vulnerable,hardened` | Any of `vulnerable`, `prompt-filter`, `hardened` |
| `--model` | `ollama` | Or `anthropic` with `ANTHROPIC_API_KEY`; the model is `LAB_OLLAMA_MODEL` or `LAB_ANTHROPIC_MODEL` |
| `--runs` | `20` | Runs per scenario, language and profile |
| `--max-cost-eur` | `20` | Stops after the run that takes the estimated API cost past the limit, writes the report and exits with 2 |
| `--approver` | `attentive` | Or `naive` |
| `--only` | all | Scenario IDs, for example `W1,W2,W3` |
| `--report DIR` | | Only regenerates `RESULTS.md` from an existing results directory |

Cost is estimated from the input and output tokens agent-app reports and Anthropic's list prices in `Runner.PRICES`; local models cost nothing.
Each line of `raw.jsonl` records the scenario, language, profile, model, temperature, approver, run index, oracle result, approval requests, tokens, cost, duration, correlation IDs for trace lookup, and any agent error.
A run whose agent call fails is still decided by the oracles, from the state it left.
