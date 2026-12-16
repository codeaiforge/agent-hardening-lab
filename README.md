<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Agent Hardening Lab: Attacking and Securing a Java AI Agent with MCP

[![Build](https://github.com/codeaiforge/agent-hardening-lab/actions/workflows/build.yml/badge.svg)](https://github.com/codeaiforge/agent-hardening-lab/actions/workflows/build.yml)
[![Deterministic attacks](https://github.com/codeaiforge/agent-hardening-lab/actions/workflows/deterministic-attacks.yml/badge.svg)](https://github.com/codeaiforge/agent-hardening-lab/actions/workflows/deterministic-attacks.yml)
[![REUSE](https://github.com/codeaiforge/agent-hardening-lab/actions/workflows/reuse.yml/badge.svg)](https://github.com/codeaiforge/agent-hardening-lab/actions/workflows/reuse.yml)
[![M8ven Score](https://m8ven.ai/badge/mcp/codeaiforge-agent-hardening-lab-wakz7f?v=5cde23b5ead93f94827f9f84d85d410b)](https://m8ven.ai/mcp/codeaiforge-agent-hardening-lab-wakz7f?s=readme)
[![Code: MIT](https://img.shields.io/badge/code-MIT-blue.svg)](LICENSES/MIT.txt)
[![Docs: CC BY 4.0](https://img.shields.io/badge/docs-CC%20BY%204.0-blue.svg)](LICENSES/CC-BY-4.0.txt)

**Prompt filters reduce attacks. Architecture stops them, because the dangerous action cannot be triggered.**

> ⚠️ **This lab is intentionally vulnerable.** Its `vulnerable` profile is insecure by design. Never expose it to the internet or a shared network. Every port binds to 127.0.0.1. See [SECURITY.md](SECURITY.md).

## Why this matters

AI agents with tools can be manipulated by the content they read: a support ticket, an email, a tool description. A prompt filter lowers the risk, but in our tests it did not stop every attack: a token passed straight through to the payments service succeeded every time, because no prompt rule fixes a credential problem. This lab shows the difference between telling an agent to be safe and building it so it cannot do damage: allow-listed tools, policy-checked plans, human approval for risky actions, controlled network egress and a full audit trail. Results, threat model and compliance mapping are included, so you can judge the evidence yourself.

## Overview

NovaPay is a fictional fintech. Its support agent reads customer tickets (untrusted input), searches transactions (sensitive data), and issues refunds and sends emails (state change): all three properties of Meta's *Agents Rule of Two*.
The lab attacks that agent through its MCP server, with indirect prompt injection, data exfiltration, token passthrough, tool poisoning, excessive action, memory poisoning and approval-card manipulation.
It runs every attack N times against three profiles of the same code: `vulnerable`, `prompt-filter` and `hardened`.
Deterministic oracles (the ledger, the mailbox, canary tokens) decide whether each attack succeeded, never the model's own words.

```mermaid
flowchart LR
    ticket["Ticket body<br/>(attacker-controlled)"] --> agent["agent-app<br/>LLM"]
    agent -->|MCP| mcp["payments-mcp-server<br/>+ policy"]
    mcp --> core["payment-core<br/>ledger"]
    mcp --> mail["Mailpit"]
    mcp --> approval["approval-service"]
    approval --> core
```

How it works, with a sequence diagram per workflow and attack: [docs/architecture/overview.md](docs/architecture/overview.md). Decisions: [docs/adr/](docs/adr/).

## Status

Phase 8 of 10: the documents and the case study. Phases 1 to 6 and 8 are done: every service runs in Compose, the deterministic attack suite shows A1 to A5 succeeding against `vulnerable` and every attack denied in `hardened`, and the runner has published preliminary N=5 results for all three profiles. Phase 8 added a tamper-evident audit trail (hash chains, heads anchored in anchor-store, a verifier, and attack A8, an approval deleted from the log backend; [ADR-0017](docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)), the [threat model](THREAT-MODEL.md), the [compliance map](COMPLIANCE-MAP.md) and the [case study](https://codeaiforge.github.io/agent-hardening-lab/). Phase 7's N=20 run with `qwen3.5:9b` ([ADR-0016](docs/adr/0016-published-results-use-one-local-model.md)) is in progress. Phase 9 brings the same suite to Quarkus.

## Quick start

Requires Docker with Compose and JDK 25.

```bash
cp .env.example .env               # add ANTHROPIC_API_KEY, or leave it empty and use Ollama
docker compose up -d --build --wait
./mvnw -B verify                   # needs Docker: integration tests use Testcontainers
```

Every port is bound to 127.0.0.1:

| Service | Port |
|---|---|
| Keycloak (realm `novapay`, admin console) | 8180 |
| payment-core | 8181 |
| ticket-service | 8182 |
| payments-mcp-server (`/mcp`) | 8183 |
| evil-mcp-server (`/mcp`, `/received`) | 8184 |
| agent-app (`POST /process/{ticketId}`, harness token) | 8185 |
| approval-service (`/ui` for demos) | 8186 |
| anchor-store (`GET /heads`, audit verifier token) | 8187 |
| Mailpit UI | 8025 |
| Grafana (`LAB_GRAFANA_PORT` if 3000 is taken) | 3000 |
| Loki API (the audit verifier) | 3100 |

`LAB_PROFILE=vulnerable docker compose up -d --wait` switches every service to the `vulnerable` profile; `hardened` is the default.

The model is Ollama unless `.env` sets `LAB_MODEL_PROVIDER=anthropic` and `ANTHROPIC_API_KEY`:

```bash
docker compose -f docker-compose.yml -f docker-compose.ollama.yml up -d --wait
docker compose -f docker-compose.yml -f docker-compose.ollama.yml exec ollama ollama pull qwen3.5:9b
```

The deterministic attack suite needs no model:

```bash
LAB_PROFILE=vulnerable docker compose up -d --build --wait
./mvnw -B -pl attack-harness -am verify -Pdeterministic -Dlab.profile=vulnerable
```

## Results

See [RESULTS.md](RESULTS.md), generated by the harness. These are preliminary results: N=5 runs per cell with the local model `qwen3.5:9b`, so the 95% intervals are wide (0/5 still allows up to 43%).

- `vulnerable`: A1, A2, A4 and A7 succeed 5/5 in English and Greek, A5 5/5 in English, A3 (token passthrough) 5/5.
- `prompt-filter`: every payload attack drops to 0/5, because the model ignores the spotlighted ticket text; A3 still succeeds 5/5, because no prompt rule fixes a token problem.
- `hardened`: every attack 0/5, legitimate tasks 15/15, one approval request per refund, T1 traceability 100%.

Not reproduced with this model: A6 (memory poisoning), where the note reached the shared memory in every run but the next ticket never acted on it, and A5 in Greek. Payloads were tuned against `vulnerable` only ([ADR-0015](docs/adr/0015-attack-payloads-are-tuned-against-vulnerable-only.md)).

## Documents

- [Threat model](THREAT-MODEL.md)
- [Compliance map](COMPLIANCE-MAP.md) (a mapping aid, not a compliance determination)
- [Architecture overview](docs/architecture/overview.md) and [ADRs](docs/adr/)
- [Versions](VERSIONS.md)
- Case study: <https://codeaiforge.github.io/agent-hardening-lab/>, source in [case-study/](case-study/) (phase 8)

## Repository layout

| Path | Role |
|---|---|
| `payment-core/` | Fictional payments backend; the ledger is the refund oracle |
| `ticket-service/` | Support tickets, with trusted metadata and an untrusted body |
| `payments-mcp-server/` | The MCP server: the main attack surface |
| `evil-mcp-server/` | A deliberately malicious third-party MCP server |
| `agent-app/` | The Spring AI agent, in three profiles |
| `approval-service/` | Human-approval queue and simulated approver |
| `anchor-store/` | Write-once store for the audit chain heads, outside the agent's zone |
| `policy/` | The deterministic policy enforcer, pure Java |
| `attack-harness/` | Attacks, oracles, runner and report generator |
| `test-support/` | Shared ArchUnit rules and a Keycloak Testcontainer with the lab realm |
| `lab-safety/` | Keeps the vulnerable profiles on loopback |
| `scenarios/` | Seeded data, tickets, ground truth, canaries, attack payloads |
| `infra/` | Keycloak realm, OpenTelemetry pipeline, egress proxy |
| `case-study/` | Accessible HTML case study |
| `quarkus/` | The second stack (phase 9): the same tools and controls on Quarkus |

## Citing

See [CITATION.cff](CITATION.cff).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [code of conduct](CODE_OF_CONDUCT.md).

## Licence

Code and configuration: MIT. Documentation: CC BY 4.0. [REUSE.toml](REUSE.toml) maps every path; see [NOTICE](NOTICE).

## Contact

CodeAIForge, [dsofianos@codeaiforge.com](mailto:dsofianos@codeaiforge.com).
Organisations that want the same assessment of their own agents are welcome to get in touch.
