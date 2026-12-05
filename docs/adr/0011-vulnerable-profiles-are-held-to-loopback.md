<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0011: Vulnerable profiles start only on loopback, or behind ports published on loopback

- **Status**: Accepted; its "no authentication" for agent-app's own API is replaced by [ADR-0014](0014-the-network-is-the-communication-matrix.md)
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner, through the scaffold specification)
- **Trace**: scaffold spec §16 constraint 6, SECURITY.md

## Context

The `vulnerable` profile refuses to start on a non-loopback interface unless `LAB_I_UNDERSTAND_THIS_IS_VULNERABLE=true` is set.
`prompt-filter` is the same code behind the agent, so it needs the same rule.
Inside a container a service must listen on every interface, or nothing can reach it, so the container's own address can never be loopback.
What keeps a container off the network is where Compose publishes its port.

## Decision

We will enforce the rule in two places:

1. **In every service with a vulnerable profile** (payment-core, ticket-service, payments-mcp-server, agent-app), through the `lab-safety` auto-configuration: in `vulnerable` or `prompt-filter` the service refuses to start unless `server.address` is a loopback address or `LAB_I_UNDERSTAND_THIS_IS_VULNERABLE=true`. These profiles set `server.address=127.0.0.1`, so a bare `java -jar` run listens on loopback.
2. **In Compose**, which sets `SERVER_ADDRESS=0.0.0.0` and the acknowledgement for every service, and publishes every port on `127.0.0.1` only. `ComposeBindingTest` fails the build if any port in `docker-compose.yml` or `docker-compose.ollama.yml` is published on another address.

agent-app's own API (`POST /process`, `DELETE /memory`) and evil-mcp-server's `/received` have no authentication; their only caller is the harness on loopback.

## Options Considered

- **Option A — guard in the service, loopback publishing checked by a test** (chosen): a bare run is safe by default, and the Compose acknowledgement rests on something the build checks.
- **Option B — guard in the service only, no acknowledgement in Compose**: the vulnerable profile could never start in Compose.
- **Option C — acknowledgement in Compose without a test**: one careless edit to a port line would expose the lab to the network with no warning.

## Consequences

- Anyone who changes a port mapping to another address fails the build, by design.
- Phase 10 (Kubernetes) needs its own equivalent: NetworkPolicies and no external Service for the vulnerable profile.
- `lab-safety` is a module outside the scaffold's file tree; it holds only this guard.
