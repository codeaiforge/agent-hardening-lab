<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0001: Security decisions are enforced in deterministic code, by a plan the model cannot change

- **Status**: Accepted
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner, through the scaffold specification)
- **Trace**: scaffold spec §1 principle 1, §7.1, §7.9, §16 constraint 1; A1, A2, A5

## Context

The NovaPay agent reads untrusted ticket bodies, sees sensitive data and can refund and email (all three properties of the Rule of Two).
A model that reads attacker text can be made to request any tool call it is able to make.
The lab's thesis is that architecture, not wording, stops the dangerous action.
Where the decision to allow a tool call is taken decides whether that thesis can be tested.

## Decision

We will assume the model is compromised and decide every tool call in deterministic code, using plan-then-execute:

- A **planner** sees only the ticket's trusted metadata (category, customer ID, transaction ID), never its body, and produces a `Plan`: an allow-list of tool calls with parameter constraints, for example `issue_refund(transactionId = T, amount ≤ original(T), destination = originalInstrument(T))`.
- The plan is stored **server-side in payments-mcp-server**, bound to the session; the executor receives only a reference to it.
- The **executor** model may read the body. Every tool call it makes is checked inside payments-mcp-server by the `policy` library against the active plan. A call outside the plan is denied and logged as `policy.decision`.
- `policy` is pure Java with no dependency outside the JDK (ArchUnit enforces it), used as an application-layer decorator around the use cases (scaffold spec §5.9).

## Options Considered

- **Option A — plan-then-execute, enforced in the MCP server** (chosen): the check sits next to the action, in the trust zone that owns it; a compromised agent-app cannot skip it. The planner never sees attacker text, so the plan cannot be injected.
- **Option B — enforcement in agent-app, before the MCP call**: simpler, but agent-app is the component that reads attacker text. A bug or a second MCP client bypasses the check.
- **Option C — prompt-level defences only**: the `prompt-filter` profile measures exactly this; it is the comparison, not the control.

## Consequences

- The executor cannot widen its own permissions: the plan is not in its context to edit.
- Every hardened control becomes unit-testable without a model, and the deterministic attack tests (scaffold spec §13) can replay an injected model's tool calls exactly.
- Legitimate tasks the planner did not foresee are denied. The legitimate-task success rate in `RESULTS.md` makes that cost visible.
- A jailbreak that stays inside the plan (for example, a misleading email body to the right customer) is not stopped. It is a residual risk in `THREAT-MODEL.md`.
