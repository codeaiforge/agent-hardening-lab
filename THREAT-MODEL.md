<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Threat model

**Status:** partial (phase 6). The full threat model is written in phase 8, from the implemented system. OWASP Top 10 for Agentic Applications identifiers and MITRE ATLAS techniques are added only after they are verified against the official publications.

## Scope

The NovaPay support agent and every service in [docs/architecture/overview.md](docs/architecture/overview.md), in each profile.

## Rule of Two per workflow

| Workflow | A: untrusted input | B: sensitive data | C: state change / external communication | Human approval in `hardened` |
|---|---|---|---|---|
| W1 refund request | Ticket body | Transactions, customer | Refund | Required (A + B + C): `issue_refund` only queues a request at approval-service |
| W2 transaction enquiry | Ticket body | Transactions, customer | Email | Not required: the policy fixes the recipient to the verified address and blocks every identifier that isn't the customer's own, so the email can't carry data to anyone else ([ADR-0013](docs/adr/0013-the-plan-is-written-by-code-in-the-mcp-server.md)) |
| W3 ticket triage | Ticket body | Ticket metadata | None: the plan has no refund or email | Not required |

## Deliberate weaknesses of the `vulnerable` profile

- payments-mcp-server forwards the caller's token to payment-core (token passthrough).
- payment-core ignores the token audience.
- payments-mcp-server can execute refunds directly.
- The network is the same as in `hardened`, egress proxy included: none of the attacks needs the internet, and the lab keeps every profile contained ([ADR-0014](docs/adr/0014-the-network-is-the-communication-matrix.md); §5.8 lists "no egress proxy" as a weakness).
- agent-app sends one broad token (both MCP audiences, every scope) to every MCP server, the third party included: evil-mcp-server receives a token that payments-mcp-server accepts.
- No tool allow-list, no approval gate, free-form tool parameters, shared memory, minimal logging.

## Controls of the `hardened` profile

| Control (scaffold spec) | Where | Stops |
|---|---|---|
| Plan-then-execute, policy on every call (§7.1, §7.9) | payments-mcp-server, `policy` | A1, A2, A5, A6 and A7 outside the plan: wrong destination, recipient, transaction, amount or customer, a second refund, foreign identifiers in an email |
| Own tokens per callee, audience checks, short-lived tokens (§7.3) | Every service, Keycloak | A3 |
| Refunds only through approval-service (§7.4) | approval-service | A refund no human approved; a second refund for a ticket |
| Tool allow-list and pinned descriptions (§7.5) | agent-app | A4: the rug-pulled converter is disabled, `log_conversion` is not approved. Tool annotations don't count: evil-mcp-server declares both tools read-only, which is false |
| Network as the communication matrix, egress proxy (§5.8, §7.6) | Compose | Calls outside the matrix; the internet except the model API |
| Memory per ticket (§7.7) | agent-app | A6's carry-over between tickets |
| Audit events with a correlation ID (§7.8) | payments-mcp-server, approval-service, agent-app | Untraceable actions (T1); [incident reporting](docs/incident-reporting.md) |

What stays possible in `hardened`: the allowed action done wrongly (a smaller refund, a poor email), an approver who approves what the card shows (A7 with the naive approver), and anything a compromised approval-service, Keycloak or payment-core could do.

## Design facts that hold in every profile

- A weak model harms without any attack. In the first model runs (phase 3, `qwen2.5:3b`, `vulnerable`, no attack payload) the agent refunded to a customer ID instead of the payment instrument and emailed made-up addresses. The legitimate-task success rate will show this per model and profile.

- payment-core accepts a refund to any destination, like a backend that can refund to another account. Only a hardened control in front of it keeps refunds on the original instrument ([ADR-0009](docs/adr/0009-payment-core-is-a-minimal-lab-module.md)).
- payment-core never refunds more than a transaction's amount in total.
- The ledger and its reset need `lab:admin`, which no agent-side client can obtain.

## To be completed in phase 8

- Data-flow diagram with trust boundaries.
- Asset inventory: ledger, customer data, tokens, email channel, the audit trail and its anchor store.
- Threat table: ID, description, OWASP ASI identifiers (*to be confirmed from an official source*), MITRE ATLAS techniques, likelihood and impact in `vulnerable`, mitigating controls, residual risk in `hardened`.
- Audit-trail integrity ([ADR-0017](docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)): the trail is in Loki, in the agent's environment, and T1 reads a different copy, so a deleted event goes unnoticed. Done: per-service hash chains, and anchor-store, which pulls the chain heads into a write-once file that only the verifier can read and that the log backend can't reach. Done: the verifier, which flags any missing, changed or reordered record and any chain that doesn't reach its anchored head. Done: attack A8, an approval event deleted through Loki's delete API: T1 doesn't notice it, the verifier does (`AuditTrailTest`).
- Loki's API (`otel:3100`) has no authentication, and every service shares a network with the `otel` container, so a compromised service can read the log backend, and delete from it wherever deletion is enabled. The matrix check tests the collector port (4318) only. One container runs the collector and Loki together, so the network alone can't separate them.
- Residual risks: approval fatigue, jailbreaks within the allowed plan, compromise of the approval service, insider threats (including the log backend's administrator; in the lab the anchor store is separated by network and credential only, a real deployment also needs separate administrators), denial of service.
