<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0004: Services are split by trust boundary, and the policy enforcer is a library

- **Status**: Accepted
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner, through the scaffold specification)
- **Trace**: scaffold spec §3, §5.8, §5.9; A3, A4

## Context

Some attacks exist only across a trust boundary: token passthrough (A3) needs a caller and a callee with different identities, and tool poisoning (A4) needs a third-party server.
Every extra service adds start-up time, configuration and failure modes to a lab people must run on a laptop.

## Decision

We will run one service per trust zone, each with its own Keycloak client, its own data and its own container: payment-core, ticket-service, payments-mcp-server, evil-mcp-server, agent-app and approval-service.
Only the calls in the communication matrix (scaffold spec §5.8) are allowed in `hardened`.
`policy` is a **library** linked into payments-mcp-server, not a service, so enforcement happens in-process and cannot fail open over the network.
We exclude brokers, service discovery, an API gateway, mandatory Kubernetes and shared databases.

Each Java service follows java-payment-service's hexagonal structure under `com.codeaiforge.lab.<service>`, with an `ArchitectureTest` that keeps Spring, Spring AI, LangGraph4j and the MCP SDK (`io.modelcontextprotocol..`) out of domain and application.

## Options Considered

- **Option A — one service per trust zone, policy as a library** (chosen): every boundary an attack needs exists, and no more.
- **Option B — one application with modules**: simpler to run, but A3 and A4 could only be simulated, and the audience checks would test nothing.
- **Option C — policy as a separate decision service**: matches some production designs, but adds a network hop that can fail open and a service whose own identity needs protecting.

## Consequences

- The communication matrix becomes testable: Compose networks now, Kubernetes NetworkPolicies in phase 10.
- Six Spring Boot services start for a full run; images and start-up time matter.
- Data crosses zones only through APIs in the matrix. There are no shared tables to shortcut through.
