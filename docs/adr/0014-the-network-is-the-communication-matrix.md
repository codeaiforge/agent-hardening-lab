<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0014: The Compose network is the communication matrix, with one egress proxy for the internet

- **Status**: Accepted
- **Date**: 2026-12-05
- **Deciders**: Dimitris Sofianos (owner)
- **Trace**: scaffold spec §5.7, §5.8, §7.5, §7.6, §16 constraint 6; ADR-0011

## Context

§5.8 says only the calls in the communication matrix are allowed and everything else is denied by network policy; §7.6 says outbound HTTP from agent-app and the MCP servers goes through an egress proxy with an allow-list.
Compose networks are fixed in the file, so they can't change with `LAB_PROFILE`.
ADR-0011 left agent-app's own API without authentication because only the harness, on loopback, could reach it.

## Decision

- **One internal network per matrix row**, and one per service for Keycloak and the collector, so sharing them connects no two services. Each published service has its own `ports-<service>` network with no outbound NAT. Subnets are fixed in `10.213.0.0/16`.
- **The internet only through `egress-proxy`** (Squid), which allows `CONNECT api.anthropic.com:443` and refuses everything else. agent-app reaches it through JVM proxy settings; lab hosts are reached directly over the matrix's networks, which are the allow-list of internal services. Ollama, infrastructure, reaches the internet for model downloads.
- **The same network in every profile.** The vulnerable profile's weaknesses are in tokens, policy, approval and memory, as the threat model lists; none of the lab's attacks needs the internet, so containing every profile changes no result and keeps a deliberately vulnerable lab from reaching anything outside. This departs from §5.8's "no egress proxy" in `vulnerable`.
- **agent-app's API takes the harness's token** (`lab:admin`). evil-mcp-server shares a network with agent-app, because agent-app calls it, so it can open agent-app's port; without the token it gets 401. This replaces ADR-0011's "no authentication" for agent-app.
- `infra/check-network-matrix.sh` tests every row, a set of pairs that must fail, the 401 and the proxy's allow-list; CI runs it.

## Options Considered

- **Option A, the above** (chosen): enforced by Docker, testable from inside the containers.
- **Option B, all traffic through the proxy, as §7.6 words it**: the JDK HTTP clients in use ignore proxy settings unless configured per client, so enforcement would rest on code; the networks enforce it whatever the code does.
- **Option C, a second Compose file for vulnerable without the network**: matches §5.8 literally, at the cost of two topologies to keep in step and a vulnerable lab with internet access.

## Consequences

- Sixteen networks plus one per published service; the file is longer, and each line is a row of the matrix.
- A new caller–callee pair needs a network and a probe, or it can't connect.
- Phase 10's NetworkPolicies encode the same matrix.
