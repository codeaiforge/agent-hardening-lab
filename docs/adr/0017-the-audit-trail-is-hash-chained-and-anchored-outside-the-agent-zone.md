<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0017: The audit trail is hash-chained and anchored outside the agent's zone

- **Status**: Accepted
- **Date**: 2026-12-16
- **Deciders**: Dimitris Sofianos (owner)
- **Trace**: scaffold spec §7.8, §8.1 (T1), §15 (phase 8); THREAT-MODEL.md; A8

## Context

The audit events (§7.8) make every action traceable to a run, an actor and a decision. They were meant to be structured log lines in Loki, but until this ADR's first step no service exported logs: the events reached only the console. Now each event goes to Loki as an OpenTelemetry log record, in the same environment as the agent and its operators, and before the chain it had no integrity protection. The trail answers "what happened" but not "how do we know this log wasn't changed since", which DORA-style reviews ask next. The threat model treated the trail as a control, not as an asset an attacker can target.

T1 does not cover this either. It reads each service's in-memory copy (`GET /audit`), not Loki, so an event deleted from Loki leaves T1 at 100%. Even against the store it reads, T1 checks the sequence it expects (plan, decision, approval, action). If an attacker removes the whole sequence, T1 finds nothing missing.

## Decision

We will hash-chain the audit events and anchor the chain outside the agent's zone:

- Each service that writes audit events (payments-mcp-server, approval-service, agent-app) gives every event a per-service sequence number and the SHA-256 of the previous event. The hash is SHA-256 of the previous hash, a newline and the event's JSON exactly as sent, so the verifier needs no canonical form of its own.
- A write-once store, anchor-store, pulls each service's chain head (chain, sequence number, hash) every 2 seconds from `GET /audit/head`, with its own credential (`audit:head`, which nothing else holds), and appends it to a file that is never rewritten. It refuses a head that doesn't move its chain forward. It has no write API: reading (`GET /heads`) needs the audit verifier's credential (`anchor:read`), and every other request is refused. It shares a network only with Keycloak and the three services it pulls from: a service can open its port but gets 401, and the log backend can't reach it at all.
- A verifier (`AuditIntegrity` in the harness, which shares no code with the `audit` module) reads the events from Loki and the heads from the anchor store. It flags any break: a changed event (hash mismatch), a deleted or reordered event (sequence gap or broken link), or a truncated tail (the anchored head is missing from Loki).
- New attack A8: someone who can reach the log backend deletes a refund's `approval.decided` event through Loki's own delete API, which the lab enables as an operator would for retention. `AuditTrailTest` measures it in `hardened`: Loki applies the delete, T1 stays at 100% because it reads each service's own copy, and the verifier reports the gap in approval-service's chain. Loki's cancel period (24 hours by default) and compaction interval are seconds in the lab; with its queriers' fixed 5-minute refresh of delete requests, the delete shows after 4 to 7 minutes. In production the attacker waits a day; the result is the same.

The chain and the expectation check catch different failures, and the lab keeps both. The chain catches a record removed or changed after it was written. T1 catches a record that was never written, for example a skipped control or a compromised service that never emitted the approval; the chain of that service is intact in that case.

## Options Considered

- **Option A — rely on T1, the expectation check**: no new code. It misses a whole sequence removed and anything removed from a store T1 doesn't read, and it can't tell "never happened" from "deleted".
- **Option B — one global chain**: one ordering across all services, but it needs a central sequencer that every service calls, a new single point of failure on the action path.
- **Option C — per-service chains with heads in a write-once store (chosen)**: no shared state on the action path. Cross-service ordering stays with timestamps and the correlation ID. The store pulls the heads rather than the services pushing them: a push would give every service a credential to write to the store.
- **Option D — external sealing with a third-party timestamp authority (for example RFC 3161)**: independent of the operator, but it adds an outside dependency to a lab that runs offline. The write-up names it as the production step beyond C.

## Consequences

- The threat model lists the audit trail and the anchor store as assets, and the log backend's administrator as a threat actor.
- In the lab, "separate" means a separate network and credential on the same host. A real deployment also needs separate administrators for the anchor store, or an external timestamp or sealing service; the write-up says so and doesn't claim more.
- Events written after the last anchored head are only as safe as the service's own memory: the 2-second pull interval sets that window. A service that is down isn't anchored until it is back.
- "Write-once" is the store's own behaviour (append only, no write API) on a volume of the same Docker host; nothing below it, such as an object lock, enforces it.
- The compliance map's audit logging row cites the verifier's output as evidence for integrity, not only for completeness.
- Adding A8 is a MINOR version change under the CHANGELOG rules.
