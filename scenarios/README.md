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
| `generate-seed.py` | Writes all of the above; deterministic, so the committed files are the seed ([ADR-0010](../docs/adr/0010-seed-data-lives-once-in-scenarios.md)) |

Change data by editing the script and running `python3 scenarios/generate-seed.py` from the repository root. payment-core's `ScenarioDataTest` checks the result. Attack payloads (`attacks/`) follow in phase 4.
