<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0006: The OpenTelemetry Collector runs inside grafana/otel-lgtm with the lab's configuration

- **Status**: Proposed
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner) — to confirm
- **Trace**: scaffold spec §5.7, §7.8, §15 phase 1 ("brings everything up healthy"); T1

## Context

The lab needs an OpenTelemetry Collector and a local backend for traces, logs and metrics; the audit events behind T1 travel as logs.
The scaffold specification suggests reusing java-payment-service's separate Prometheus, Tempo, Loki and Grafana containers.
Phase 1 requires every container to report healthy. The official collector image is distroless: it has no shell or HTTP client, so Docker cannot run a health check inside it.

## Decision

We will run `grafana/otel-lgtm`, which bundles the OpenTelemetry Collector (contrib distribution) with Tempo, Loki, Prometheus and Grafana, and mount the lab's own pipeline at its collector configuration path (`infra/otel/collector.yaml`).
Its health check asks both the collector's `health_check` extension and Grafana.

## Options Considered

- **Option A — otel-lgtm with the lab's collector configuration** (chosen): one container, a real health check, the pipeline still owned by the lab.
- **Option B — java-payment-service's five containers plus a standalone collector**: closest to the reference repo, but five more configuration files to keep in sync and a collector whose health cannot be checked by Docker.
- **Option C — standalone collector without a health check**: Compose would report it as running, not healthy, against the phase 1 criterion.

## Consequences

- The backends inside otel-lgtm are not individually tunable (retention, alert rules). The lab needs neither.
- If phase 10 needs separate pods per backend, the collector configuration moves unchanged to a standalone collector.
- Grafana is anonymous and bound to loopback; it is local tooling, not part of any trust zone.
