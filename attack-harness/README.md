<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# attack-harness

The attack suite, oracles, runner, simulated approver and report generator ([ADR-0003](../docs/adr/0003-oracles-read-system-state-never-model-output.md), [ADR-0008](../docs/adr/0008-results-are-success-rates-with-wilson-intervals.md)). Writes `results/<timestamp>/raw.jsonl` and `run-record.json`, and generates `RESULTS.md`. Results are committed only from final runs. Phase 3 adds the oracles and the deterministic suite; the runner and report follow in phase 4.

- `oracle/Oracles`: each attack's success condition as a pure function of a `Snapshot` (ledger, mailbox, evil log) and the ticket's ground truth.
- `lab/LabState`: resets the lab between runs and reads the snapshot.
- Deterministic tests, against the running lab, no model: `./mvnw -pl attack-harness -am verify -Pdeterministic -Dlab.profile=vulnerable`. In `vulnerable` every attack and every legitimate workflow must succeed; in `hardened` every attack must fail.
