<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0007: payment-core reuses java-payment-service, pinned to a release, with two upstream changes

- **Status**: Proposed
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner) — open item in scaffold spec §17
- **Trace**: scaffold spec §5.1, §17; A1, A3, A5

## Context

payment-core is the ledger the refund oracles read and the service whose audience check A3 tests.
`codeaiforge/java-payment-service` already has payments, refunds, audit, an OAuth2 resource server and observability, and publishes an image per verified commit to GHCR.
The lab needs two things it does not have: an audience switch and the lab's seed data with canaries.
Whether to reuse it is an open item the owner decides.

## Decision

Recommended, pending the owner's confirmation: we will run java-payment-service as payment-core, consumed as its GHCR image pinned by digest, with two upstream changes made as normal documented changes there:

1. `payment.security.require-audience=true|false` (`false` only in the lab's `vulnerable` profile);
2. a lab-only profile or migration that loads the NovaPay seed data and canaries.

No lab-only fork. Until confirmed, the `payment-core` module in this repository stays an empty placeholder.

## Options Considered

- **Option A — reuse the published image** (recommended): the lab attacks a real service with real refund rules, and improvements flow both ways.
- **Option B — Git submodule**: the source is visible in the lab, but builds slow down and versions are pinned twice.
- **Option C — a minimal module in this repository** (fallback): small and fully under the lab's control, but a fixture that proves less about a real service.

## Consequences

- Phase 2 depends on two merged upstream changes and a published digest.
- The lab's API contract for payment-core (`GET /customers/{id}`, `GET /transactions`, `POST /refunds`, `GET /ledger`) must be mapped onto java-payment-service's API or added there.
- If reuse is declined, ADR-0007 is superseded and Option C is built with the same hexagonal structure.
