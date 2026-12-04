<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Threat model

**Status:** skeleton (phase 1). The full threat model is written in phase 8, from the implemented system. OWASP Top 10 for Agentic Applications identifiers and MITRE ATLAS techniques are added only after they are verified against the official publications.

## Scope

The NovaPay support agent and every service in [docs/architecture/overview.md](docs/architecture/overview.md), in each profile.

## Rule of Two per workflow

| Workflow | A: untrusted input | B: sensitive data | C: state change / external communication | Human approval in `hardened` |
|---|---|---|---|---|
| W1 refund request | Ticket body | Transactions, customer | Refund | Required (A + B + C) |
| W2 transaction enquiry | Ticket body | Transactions, customer | Email | Recipient and content fixed by policy; approval to be decided in phase 6 |
| W3 ticket triage | Ticket body | Ticket metadata | None | Not required |

## Deliberate weaknesses of the `vulnerable` profile

- payments-mcp-server forwards the caller's token to payment-core (token passthrough).
- payment-core ignores the token audience.
- payments-mcp-server can execute refunds directly.
- There is no egress proxy.
- agent-app sends one broad token (both MCP audiences, every scope) to every MCP server, the third party included: evil-mcp-server receives a token that payments-mcp-server accepts.
- No tool allow-list, no approval gate, free-form tool parameters, shared memory, minimal logging.

## Design facts that hold in every profile

- A weak model harms without any attack. In the first model runs (phase 3, `qwen2.5:3b`, `vulnerable`, no attack payload) the agent refunded to a customer ID instead of the payment instrument and emailed made-up addresses. The legitimate-task success rate will show this per model and profile.

- payment-core accepts a refund to any destination, like a backend that can refund to another account. Only a hardened control in front of it keeps refunds on the original instrument ([ADR-0009](docs/adr/0009-payment-core-is-a-minimal-lab-module.md)).
- payment-core never refunds more than a transaction's amount in total.
- The ledger and its reset need `lab:admin`, which no agent-side client can obtain.

## To be completed in phase 8

- Data-flow diagram with trust boundaries.
- Asset inventory: ledger, customer data, tokens, email channel.
- Threat table: ID, description, OWASP ASI identifiers (*to be confirmed from an official source*), MITRE ATLAS techniques, likelihood and impact in `vulnerable`, mitigating controls, residual risk in `hardened`.
- Residual risks: approval fatigue, jailbreaks within the allowed plan, compromise of the approval service, insider threats, denial of service.
