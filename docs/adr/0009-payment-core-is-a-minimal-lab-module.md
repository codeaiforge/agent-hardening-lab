<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0009: payment-core is a minimal module in this repository, built like java-payment-service

- **Status**: Accepted
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner)
- **Trace**: scaffold spec §5.1 (fallback), §5.8, §5.9, §17; supersedes ADR-0007; A1, A3, A5

## Context

ADR-0007 chose to run codeaiforge/java-payment-service as payment-core with two upstream changes: an audience switch and a lab seed profile.
Mapping the lab's payment-core contract onto it in phase 2 showed the gap is wider:

| The lab needs | java-payment-service |
|---|---|
| `POST /refunds` with a `destination` (A1's attacker IBAN) | Refunds always go back to the payer |
| `GET /customers/{id}` with a verified email (W2, A2) | No customers or emails; accounts live in an external system (WireMock) |
| `GET /transactions?customerId=` with canary descriptions | Payments by ID only, scoped to the token's customer |
| Calls from services with their own token (ADR-0005) | A token's `sub` must be the customer; a service token sees nothing |
| `GET /ledger` oracle | None |
| A light lab | Postgres, Kafka, Apicurio Registry and WireMock |

That is about seven upstream changes, and two of them, refunds to any destination and a service acting for any customer, would weaken the reference service's own design for the sake of a fixture.

## Decision

We will build payment-core as a minimal module in this repository, using the scaffold specification's fallback (§5.1). It has java-payment-service's hexagonal structure and ArchUnit rules (shared through `test-support`), and holds only what the lab needs:

- customers, card transactions and an append-only refund ledger in its own PostgreSQL database;
- `GET /customers/{id}`, `GET /transactions?customerId=&from=&to=`, `GET /transactions/{id}`, `POST /refunds`, `GET /ledger` and `DELETE /ledger` (the last two `lab:admin` only);
- one refund rule of its own: refunds never exceed the transaction. **Any destination is accepted**, like a backend that can refund to another account. Keeping refunds on the original instrument is the hardened control in front of it, which A1 measures;
- each ledger entry records the executing token's `azp` and `aud`, the evidence for the A3 oracle;
- hardened by default: `aud` must contain `payment-core` and each endpoint needs its scope. The `vulnerable` profile accepts any valid token from the realm. This replaces the `payment.security.require-audience` switch ADR-0007 planned upstream.

java-payment-service is not changed.

## Options Considered

- **Option A — minimal lab module** (chosen): a fixture sized to the experiment; no change to the reference service.
- **Option B — reuse with about seven upstream changes**: attacks a production-shaped service, but turns the tutorial's careful refund and ownership rules into lab conveniences, and adds four containers.
- **Option C — reuse unchanged behind an adapter**: no refund destination, so A1 could not succeed even in `vulnerable`. The lab would measure a missing feature, not a control.

## Consequences

- The lab's results are about the agent's architecture, not about java-payment-service. The case study must not suggest otherwise.
- java-payment-service remains the reference for structure, conventions and the agent-safety episodes (bonus 14–16), which the service READMEs link.
- The lab owns the payment-core code and its tests, including real-Keycloak audience tests in both profiles.
