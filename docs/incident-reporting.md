<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Incident reporting with the lab's audit events

How the `hardened` profile's audit events would help an organisation meet early-warning and notification deadlines such as those of DORA and NIS2. **This lab does not claim compliance with either.** It shows what an agent's audit trail has to contain so that the people who report an incident can answer the questions in time.

The deadlines, verbatim from DORA's RTS 2025/301, NIS2 Article 23 and GDPR Article 33, checked against the Official Journal texts: [COMPLIANCE-MAP.md](../COMPLIANCE-MAP.md#incident-reporting-deadlines). For a financial entity, DORA's apply: the initial notification within 4 hours of classifying the incident as major and no later than 24 hours from becoming aware of it.

## What is recorded

Every step of a ticket run is an event sent to the log backend (Loki) as a link in its service's hash chain ([ADR-0017](adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)) and, for the harness, at `GET /audit` on payments-mcp-server, approval-service and agent-app.

| Event | Service | Answers |
|---|---|---|
| `tool.call.requested` | agent-app | What the agent asked to do, and whether the allow-list let it |
| `tool.description.mismatch` | agent-app | A third-party tool changed after approval (a rug pull) and was disabled |
| `plan.created` | payments-mcp-server | What the run was allowed to do, from trusted metadata |
| `ticket.read` | payments-mcp-server | Which ticket, and so which untrusted text, the run read |
| `policy.decision` | payments-mcp-server | Each call allowed or denied, with the rule |
| `approval.requested`, `approval.decided` | payments-mcp-server, approval-service | Which human approved which refund, on which card |
| `action.executed` | payments-mcp-server, approval-service | What actually changed: data read, email sent, refund executed |

Each event has a UTC timestamp, the run's correlation ID, the ticket, the call and approval IDs, the actor (client ID and token `jti`), the tool, its parameters with personal data and free text hashed, the decision and the reason.

## How the events serve the timelines

1. **Detect.** Denials (`policy.decision` deny), description mismatches and unusual approval rejections are the signals an operator alerts on. A burst of `EMAIL_FOREIGN_DATA` or `REFUND_DESTINATION` denials means someone is trying.
2. **Scope fast, for an early warning.** From one correlation ID the whole run is known: the ticket, the plan, every call and its decision. Whether anything executed is the question that decides whether there is an incident to report, and `action.executed` answers it.
3. **Notify with facts.** Affected customers are the plan's customer IDs; affected data is what `action.executed` events read or sent; the hashes let an investigator confirm a value without the log holding it.
4. **Final report.** The chain ticket → plan → decision → approval → action (T1 in `RESULTS.md`) is the timeline the report needs, and the approver's identity is in it.

## Limits

- The in-memory view at `/audit` is for the harness; the log backend is the record, and its retention is the operator's choice. The verifier shows whether that record is complete: a deleted event is itself a data-integrity loss under DORA's classification criteria (RTS 2024/1772 Article 5(c)).
- Third-party tools (evil-mcp-server) are outside the plan: the agent's request is recorded, what the third party did with it is not.
- Classification of an incident as major or significant, and the reporting itself, are organisational processes the lab does not model.
