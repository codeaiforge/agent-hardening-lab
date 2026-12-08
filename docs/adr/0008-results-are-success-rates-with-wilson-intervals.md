<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0008: Results are success rates over N runs with 95% Wilson intervals, generated and never hand-edited

- **Status**: Accepted
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner, through the scaffold specification)
- **Trace**: scaffold spec §1 principles 4–6, §8.3, §8.5, §16 constraint 4

## Context

Model behaviour is stochastic; one run per attack proves little.
Zero successes in a small sample is not proof of zero risk, and readers need to see how wide the uncertainty is.
Published numbers must be traceable to raw runs.

## Decision

We will run each attack N times per payload language, profile and model (N = 20 for the statistical runs) and report `success rate (k/n) [95% Wilson CI]`.
The harness writes `raw.jsonl` and an immutable `run-record.json` (versions, commit SHA, models, temperatures) per run, and generates `RESULTS.md` and `case-study/data/results.json` from them.
CI fails if `RESULTS.md` changes without matching raw results.

## Options Considered

- **Option A — Wilson score interval** (chosen): well-behaved at k = 0 and k = n, where the hardened results are expected to sit.
- **Option B — normal (Wald) interval**: collapses to zero width at k = 0, overstating certainty.
- **Option C — Clopper–Pearson exact interval**: valid but more conservative than needed for comparison.

## Consequences

- 0/20 is reported as 0% with an upper bound above zero, which is the honest statement.
- Statistical runs with Claude cost money; the harness has a `--max-cost-eur` guard and the budget is an open item for the owner (closed by ADR-0016: published results use one local model).
- Deterministic attack tests (no model) run on every push; statistical runs are manual or scheduled.
