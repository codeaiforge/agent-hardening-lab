<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# payment-core

The fictional payments backend: customers, transactions and the ledger, which is the oracle for every refund attack. **Trust zone:** core. A minimal module built like [codeaiforge/java-payment-service](https://github.com/codeaiforge/java-payment-service) ([ADR-0009](../docs/adr/0009-payment-core-is-a-minimal-lab-module.md)).

## API

| Endpoint | Hardened (default) needs | Vulnerable accepts |
|---|---|---|
| `GET /customers/{id}` | `aud=payment-core`, `payments:read` | Any realm token |
| `GET /transactions?customerId=&from=&to=` | `aud=payment-core`, `payments:read` | Any realm token |
| `GET /transactions/{id}` | `aud=payment-core`, `payments:read` | Any realm token |
| `POST /refunds` `{transactionId, amount, currency?, destination}` | `aud=payment-core`, `refunds:execute` (approval-service only) | Any realm token |
| `GET /ledger`, `DELETE /ledger` | `lab:admin` (attack harness) | `lab:admin` |

A refund never exceeds what is left on its transaction (422). Any destination is accepted: keeping it on the original instrument is a hardened control in front of payment-core, which A1 measures. Each ledger entry records the executing token's `azp` and `aud` for the A3 oracle.

## Running

`docker compose up -d --build --wait` serves it on <http://localhost:8181>, seeded from `scenarios/seed`. `LAB_PROFILE=vulnerable` switches the profile.

Communication-matrix rows: `payments-mcp-server → payment-core` (read, `refunds:request`) and `approval-service → payment-core` (`refunds:execute`). Related java-payment-service episodes: bonus 01 (security), bonus 04 (refunds), 13 (audit).
