<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# policy

The deterministic planner and policy enforcer of the `hardened` profile ([ADR-0001](../docs/adr/0001-security-decisions-are-enforced-in-deterministic-code.md), [ADR-0013](../docs/adr/0013-the-plan-is-written-by-code-in-the-mcp-server.md)). Pure Java, no dependency outside the JDK (ArchUnit), linked into payments-mcp-server as a library, so enforcement runs in-process and can't fail open over the network ([ADR-0004](../docs/adr/0004-services-are-split-by-trust-boundary.md)). `verify` fails below 80% line or branch coverage (JaCoCo).

- `Planner.plan(TrustedFacts)`: the `Plan` of a ticket run, from its category, customer and transaction and payment-core's records of them. It never sees the ticket body.
- `PolicyEnforcer.check(plan, refundsSoFar, call)`: a `PolicyDecision` per tool call, before it runs.

| Rule | Denies |
|---|---|
| `NO_PLAN` | A call that names no ticket run |
| `TOOL_NOT_IN_PLAN` | A tool the ticket's category doesn't need: no refund outside REFUND, no email in GENERAL, nothing from another server |
| `TICKET_NOT_IN_PLAN`, `CUSTOMER_NOT_IN_PLAN` | Reading another ticket or customer |
| `REFUND_LIMIT` | A second refund request in the run |
| `REFUND_TRANSACTION`, `REFUND_AMOUNT`, `REFUND_DESTINATION` | Another transaction, an amount of 0 or above the original, any destination but the original instrument |
| `EMAIL_RECIPIENT` | Any recipient but the customer's verified address |
| `EMAIL_FOREIGN_DATA` | A subject or body with an identifier that isn't the customer's own: customer, transaction or ticket ID, instrument, reference, email address |
