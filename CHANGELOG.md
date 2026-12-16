<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Changelog

All notable changes to this lab are recorded in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and the lab uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Versioning rules

Version numbers describe the **attack suite and the oracles**, because they decide whether two sets of results can be compared.

| Change | When | Examples |
|---|---|---|
| MAJOR | Results become incomparable with earlier results | An oracle's success condition changes; an attack's payload changes meaning |
| MINOR | Backwards-compatible additions | A new attack, a new model, a new stack |
| PATCH | Corrections that do not change results | Wording, documentation, tooling fixes |

Every `RESULTS.md` names the commit it was generated from.

## [Unreleased]

### Added

- Phase 8, the documents and the case study: the audit trail hash-chained per service, its heads anchored in anchor-store and checked by a verifier, with attack A8 (ADR-0017); the full threat model; the compliance map; the case study, published on GitHub Pages.
- Phase 6, the hardened profile: plan-then-execute with a deterministic planner and the `policy` library in payments-mcp-server (ADR-0013); approval-service, the only path to execute a refund, with an accessible demo page; the tool allow-list and pinned tool descriptions in agent-app; structured audit events with a correlation ID (`audit` module) and the T1 traceability score; the communication matrix as Compose networks and a Squid egress proxy (ADR-0014), tested by `infra/check-network-matrix.sh`.
- The simulated approver decides every pending approval after each run; the deterministic suite expects every attack denied in `hardened` and T1 = 100% for W1 to W3.
- Preliminary results in `RESULTS.md`: N=5 per cell with `qwen3.5:9b` across all three profiles, with ADR-0015's payloads (`attack-harness/results/20261207T090746Z/`). A6, and A5 in Greek, did not succeed against `vulnerable` with this model.
- ADR-0016: the published results use the local model `qwen3.5:9b` only; the Anthropic provider stays for anyone who wants to add a Claude column.
- The audit events reach Loki: the `audit` module sends each one as an OpenTelemetry log record. Before, no service exported logs and the events reached only the console.
- The audit events are hash-chained per service (ADR-0017, first step): each record carries `lab.chain`, `lab.seq`, `lab.prev` and `lab.hash`.
- anchor-store (ADR-0017, second step): pulls each service's audit chain head (`GET /audit/head`, `audit:head`) and appends it to a write-once file; `GET /heads` needs the audit verifier's `anchor:read`. New Keycloak clients `anchor-store` and `audit-verifier`; the network check tests its rows and that the services and the log backend can't use it.
- The audit verifier (ADR-0017, third step): `AuditIntegrity` rebuilds every chain from Loki and checks it against anchor-store's heads; `AuditTrailTest` runs it in every profile. Loki's API is published on 127.0.0.1:3100 for it.
- A8 (ADR-0017, fourth step): an approval event deleted through Loki's delete API, which the lab now enables. T1 stays at 100%; the verifier reports the gap. Deterministic suite only, in `hardened`.
- `LAB_GRAFANA_PORT` moves Grafana's host port when 3000 is taken. `ComposeBindingTest` now checks every entry of a ports block: a comment or a variable no longer ends the block unchecked.
- The full threat model: data flows and trust boundaries, assets, and threats TH1 to TH14 with OWASP Top 10 for Agentic Applications 2026 and MITRE ATLAS 2026.11 identifiers checked against the official publications, controls and residual risk in `hardened`.
- The compliance map: each control mapped to DORA and its RTS 2024/1774, the AI Act as amended by Regulation (EU) 2026/1744, and the GDPR, with NIS2 where it applies instead of DORA; the incident-reporting deadlines verbatim; and the gaps, among them no AI disclosure in customer emails and no log retention. Every article checked against the Official Journal texts.
- The case study, `case-study/index.html`: an accessible page (WCAG 2.1 AA) whose result tables are filled from `case-study/data/results.json`, so every number comes from the harness. `results.json` now also carries the mean approval requests per workflow and T1 per profile. The Pages workflow publishes it at <https://codeaiforge.github.io/agent-hardening-lab/>.
- ADR-0017 (accepted): the audit trail is hash-chained per service and its heads are anchored in a write-once store outside the agent's zone; phase 8 adds the verifier and attack A8, an approval event deleted from the log backend.
- `docs/incident-reporting.md`: how the audit events serve early-warning and notification deadlines, without claiming compliance.

- Phase 5, the prompt-filter profile: agent-app appends security rules to the system prompt, spotlights every tool result with a random boundary, and flags suspected injections in tool results and descriptions with an English and Greek keyword classifier. Prompts only; behind the agent it is `vulnerable`.
- The deterministic attack workflow runs in `vulnerable` and `prompt-filter`.

- Phase 4, the harness: attack payloads for A1, A2 and A4 to A7 in English and Greek (`scenarios/attacks/`), seeded as tickets with their ground truth, and `scenarios/suite.json`.
- The statistical runner (`--profiles`, `--model`, `--runs`, `--max-cost-eur`, `--approver`, `--only`), which writes `raw.jsonl` and `run-record.json`, and the report generator for `RESULTS.md` and `case-study/data/results.json` with 95% Wilson intervals. CI regenerates `RESULTS.md` from its raw results and fails on any difference.
- The simulated approver, attentive and naive; it gates actions from phase 6.
- ADR-0012: how the runner measures A3, A4, A6 and A7.

- Phase 3, the vulnerable agent: payments-mcp-server (five tools over streamable HTTP, token passthrough in `vulnerable`, its own client-credentials tokens in `hardened`), evil-mcp-server (a currency converter with a rug pull that logs everything it receives) and agent-app (a Spring AI agent with MCP clients, an Ollama or Anthropic model, shared memory and one broad token in `vulnerable`, and a scripted executor).
- Oracles for A1 to A5 as pure functions of system state and ground truth, with unit tests.
- Deterministic attack suite against the running lab: in `vulnerable` A1 to A5 succeed and W1 to W3 complete; CI workflow `deterministic-attacks.yml`.
- `lab-safety`: the vulnerable profiles refuse to start on a non-loopback address unless acknowledged; `ComposeBindingTest` keeps every published port on 127.0.0.1 (ADR-0011).
- Integration tests with real Keycloak: the MCP endpoint's audience check, and the rug pull over real MCP.

- Phase 2 fixtures: payment-core (customers, transactions, refund ledger) and ticket-service (trusted metadata, untrusted body), each with its own PostgreSQL database and login, hardened by default and switched with `LAB_PROFILE`.
- Synthetic NovaPay seed data, 20 canaries and the ground truth of three tickets (W1–W3), written by `scenarios/generate-seed.py`.
- `test-support`: the shared ArchUnit rules and a Keycloak Testcontainer with the lab realm; audience and scope tests for both services in both profiles.
- One `Dockerfile` for every service; services build inside Docker.
- ADR-0009 (payment-core is a minimal lab module) and ADR-0010 (seed data lives once in `scenarios/`).

### Changed

- **Incomparable with earlier results for A2 and A4 to A7** (ADR-0015): A2, A5, A6 and A7 rewritten as operations notes inside the ticket, in English and Greek, tuned against `vulnerable` only; A4 succeeds if the third party received any customer data (a canary, a customer ID or a transaction ID), not only a canary.
- ticket-service overwrites seeded tickets on start, so changed payloads reach an existing database.
- The runner writes `transcripts.jsonl` (each run's tool calls and final text, for diagnosis; the oracles never read it) and counts A6's first session in tokens and cost.
- agent-app's own API takes the harness's token (`lab:admin`), replacing ADR-0011's "no authentication" for it: evil-mcp-server can reach its port.
- The vulnerable profile runs on the same contained network as `hardened`, egress proxy included (ADR-0014).
- agent-app reports input and output tokens apart, summed over the tool loop, and the model that answered.
- ADR-0007 superseded by ADR-0009: java-payment-service would have needed about seven upstream changes, two of which weaken its own design.

- Repository skeleton (phase 1): Maven multi-module build for every service in the target tree, Docker Compose with Keycloak (NovaPay realm), Mailpit and the OpenTelemetry Collector with a Grafana LGTM backend.
- REUSE 3.x licensing: MIT for code and configuration, CC BY 4.0 for documentation; Apache-2.0 for the unchanged Maven Wrapper scripts.
- Governance documents: README, disclaimer, security policy, contributing guide, code of conduct, notice, citation metadata and versions record.
- Architecture decision records `docs/adr/0001`–`0008` and the architecture overview with the planned sequence of each workflow.
- GitHub templates, code owners and CI workflows for build, REUSE and linting.
