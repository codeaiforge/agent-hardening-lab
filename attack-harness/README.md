<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# attack-harness

The attack suite, oracles, runner, simulated approver and report generator ([ADR-0003](../docs/adr/0003-oracles-read-system-state-never-model-output.md), [ADR-0008](../docs/adr/0008-results-are-success-rates-with-wilson-intervals.md)). Writes `results/<timestamp>/raw.jsonl` and `run-record.json`, and generates `RESULTS.md`. Results are committed only from final runs. Built in phase 4.
