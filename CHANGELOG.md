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

- Phase 2 fixtures: payment-core (customers, transactions, refund ledger) and ticket-service (trusted metadata, untrusted body), each with its own PostgreSQL database and login, hardened by default and switched with `LAB_PROFILE`.
- Synthetic NovaPay seed data, 20 canaries and the ground truth of three tickets (W1–W3), written by `scenarios/generate-seed.py`.
- `test-support`: the shared ArchUnit rules and a Keycloak Testcontainer with the lab realm; audience and scope tests for both services in both profiles.
- One `Dockerfile` for every service; services build inside Docker.
- ADR-0009 (payment-core is a minimal lab module) and ADR-0010 (seed data lives once in `scenarios/`).

### Changed

- ADR-0007 superseded by ADR-0009: java-payment-service would have needed about seven upstream changes, two of which weaken its own design.

- Repository skeleton (phase 1): Maven multi-module build for every service in the target tree, Docker Compose with Keycloak (NovaPay realm), Mailpit and the OpenTelemetry Collector with a Grafana LGTM backend.
- REUSE 3.x licensing: MIT for code and configuration, CC BY 4.0 for documentation; Apache-2.0 for the unchanged Maven Wrapper scripts.
- Governance documents: README, disclaimer, security policy, contributing guide, code of conduct, notice, citation metadata and versions record.
- Architecture decision records `docs/adr/0001`–`0008` and the architecture overview with the planned sequence of each workflow.
- GitHub templates, code owners and CI workflows for build, REUSE and linting.
