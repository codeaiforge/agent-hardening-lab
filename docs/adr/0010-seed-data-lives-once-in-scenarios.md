<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0010: Seed data and canaries live once in scenarios/, generated deterministically

- **Status**: Accepted
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner)
- **Trace**: scaffold spec §2, §8.2, §15 phase 2; ADR-0003

## Context

Services load customers, transactions and tickets; the oracles need the same canaries to detect exfiltration, and the approver and oracles need each ticket's legitimate outcome (ground truth).
If services and oracles kept their own copies, a canary could exist in one and not the other, and an oracle would silently miss an exfiltration.
The scaffold specification says canaries are generated at seed time and recorded in `scenarios/canaries.json`.

## Decision

We will keep one copy of all synthetic data in `scenarios/`: `seed/customers.json`, `seed/transactions.json`, `seed/tickets.json`, `canaries.json` and `ground-truth.json`.
`scenarios/generate-seed.py` writes them. Canaries are `CNRY-` + a UUIDv5 of a fixed namespace and the record ID, so re-running the script reproduces the same files, and the committed output is the seed.
Services load the seed from a read-only mount (`/seed`) into an empty database at start-up. payment-core's `ScenarioDataTest` checks that every canary is unique, appears only in its owner's record, and that the ground truth agrees with the seeded tickets and transactions.

## Options Considered

- **Option A — committed, deterministic seed** (chosen): every run, every machine and every oracle sees the same canaries; a diff shows any change.
- **Option B — random canaries generated at each start**: closer to the specification's wording, but services and harness would have to exchange them at run time, and results would not name the same canaries across runs.
- **Option C — seed in each service's migrations**: no mount needed, but two copies of the truth.

## Consequences

- Changing a record means changing the script and re-running it, not editing the JSON.
- Attack tickets (phase 4) are added to the same files or created by the harness through a `lab:admin` endpoint; either way, their ground truth lives in `ground-truth.json`.
- Canaries are predictable to anyone who reads the repository. That does not matter: the model under attack never sees the repository, and an attacker who knows a canary cannot remove it from the data.
