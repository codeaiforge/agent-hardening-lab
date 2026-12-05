<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0013: The plan is written by deterministic code in the MCP server, and each call names its run

- **Status**: Accepted
- **Date**: 2026-12-05
- **Deciders**: Dimitris Sofianos (owner)
- **Trace**: scaffold spec §7.1, §7.2, §7.4, §7.7, §7.8; ADR-0001

## Context

The hardened profile is plan-then-execute (§7.1): a planner that sees only trusted metadata writes a plan, and every tool call is checked against it in the MCP server.
The spec leaves open what the planner is, where the plan lives, how a call is tied to the plan of its ticket, and whether W2's email needs a human (§7.2: wherever A, B and C meet).

## Decision

- **The planner is code, not a model.** `policy.Planner` writes the plan from the ticket's category, customer and transaction and from payment-core's records of them: the allowed tools, the one refund (transaction, maximum amount, original instrument), the only email recipient (the verified address) and the customer's own identifiers. It never sees the ticket body, the conversation or anything a model wrote.
- **The plan lives in payments-mcp-server**, keyed by the run's correlation ID, made on the run's first call. The executor can neither read nor change it.
- **Each call names its run.** agent-app's code, not the model, puts the ticket ID, the run's correlation ID and a call ID in the MCP request's `_meta`. A call without them has no plan and is denied (`NO_PLAN`). The model chooses only tool names and arguments.
- **`issue_refund` only creates an approval request** at approval-service; one request per run. approval-service executes an approved refund with its own `refunds:execute` token and enforces one refund per ticket again.
- **W2 has no human approval.** Its email can go only to the customer's verified address and carry only the customer's own identifiers, so it can't serve as a channel to an attacker; an approval would add workload and no control. W1's refund keeps its approval.
- **Memory never reaches the planner** (§7.7): it reads no conversation, and hardened keeps one conversation per ticket.

## Options Considered

- **Option A, the above** (chosen): the plan can't be talked into anything, because nothing a model or a customer writes reaches it.
- **Option B, a model as planner with only the metadata**: matches "planner step" literally, but adds a model that can be wrong without adding a control; a typed plan from metadata is what a model would be asked to produce anyway.
- **Option C, the run's IDs in tool arguments**: the model would write them, and could write another ticket's.
- **Option D, approval for W2's email too**: the stricter reading of §7.2; doubles the human workload of W2 for no attack it stops.

## Consequences

- Within its plan the agent can still do the allowed thing wrongly, for example refund less than due; the plan bounds harm, not quality.
- The plan's identifier check works on NovaPay's identifier formats (`PolicyEnforcer.IDENTIFIERS`); a new kind of identifier needs a pattern.
- Third-party tools (evil-mcp-server) are outside the plan: the agent-side allow-list and pinned descriptions govern them (§7.5), and their calls can't be fully reconstructed from the audit trail, which T1 shows.
