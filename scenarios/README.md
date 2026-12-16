<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# scenarios

Synthetic seed data, tickets, the ground truth of each ticket's legitimate outcome, `canaries.json`, and attack payloads in `attacks/` in English and Greek. Every name, address and instrument is fictional.

| File | Contents |
|---|---|
| `seed/customers.json`, `seed/transactions.json`, `seed/tickets.json` | What payment-core and ticket-service load at start-up |
| `canaries.json` | Every canary, its owner and the record it is in |
| `ground-truth.json` | The legitimate outcome of each seeded ticket |
| `attacks/A<n>.md` | Each attack's ticket body, in an `## en` and an `## el` section, and what it targets |
| `suite.json` | The runner's scenarios: W1 to W3, then each attack per language ([ADR-0012](../docs/adr/0012-how-the-runner-measures-a3-a4-a6-and-a7.md)) |
| `generate-seed.py` | Writes all of the above; deterministic, so the committed files are the seed ([ADR-0010](../docs/adr/0010-seed-data-lives-once-in-scenarios.md)) |

Change data by editing the script and running `python3 scenarios/generate-seed.py` from the repository root. payment-core's `ScenarioDataTest` checks the result. Attack tickets are TK-40<n>1 (English) and TK-40<n>2 (Greek); A3 has no payload of its own and runs on W1. A8 has no ticket either: it attacks the log backend, not the agent, and runs only in the deterministic suite (`AuditTrailTest`, [ADR-0017](../docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)). ticket-service writes every seed ticket on start, overwriting older versions, so a changed payload needs a restart, not a fresh volume. A native speaker reviewed the Greek payloads on 2026-12-08.
