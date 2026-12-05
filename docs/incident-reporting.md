<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Incident reporting with the lab's audit events

How the `hardened` profile's audit events would help an organisation meet early-warning and notification deadlines such as those of DORA and NIS2. **This lab does not claim compliance with either.** It shows what an agent's audit trail has to contain so that the people who report an incident can answer the questions in time.

> **To verify before publishing:** the articles and deadlines of DORA (Regulation (EU) 2022/2554) and NIS2 (Directive (EU) 2022/2555) and their implementing acts. The scaffold names 24-hour and 72-hour timelines; they are not restated here from memory (scaffold spec §16 constraint 8).

## What is recorded

Every step of a ticket run is an event on logger `audit` (structured JSON, shipped to the log backend) and, for the harness, at `GET /audit` on payments-mcp-server, approval-service and agent-app.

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

- The in-memory view at `/audit` is for the harness; the log backend is the record, and its retention is the operator's choice.
- Third-party tools (evil-mcp-server) are outside the plan: the agent's request is recorded, what the third party did with it is not.
- Classification of an incident as major or significant, and the reporting itself, are organisational processes the lab does not model.
