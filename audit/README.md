<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# audit

Structured audit events with a correlation ID per ticket run (scaffold spec §7.8). A Spring Boot auto-configuration used by payments-mcp-server, approval-service and agent-app.

- `AuditEvent`: type, UTC timestamp, correlation, ticket, call and approval IDs, actor (client ID and token `jti`), tool, parameters, decision, rule and reason. Personal data and free text (`to`, `destination`, `subject`, `body`, `details`, `reason`) are replaced by the first 12 hex digits of their SHA-256.
- `AuditLog`: sends each event as an OpenTelemetry log record, which the collector delivers to Loki (it needs `management.opentelemetry.logging.export.otlp.endpoint`), writes it on logger `audit` for the console, and keeps the latest 10 000 for `GET /audit` (`?correlationId=`) and `DELETE /audit`, which the harness uses for T1. Each service secures them (`lab:admin`).
- Hash chain ([ADR-0017](../docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)): every start of a service begins a chain `<service>-<8 hex>`. Each record's body is the event as JSON; its attributes `lab.chain`, `lab.seq`, `lab.prev` and `lab.hash` link it, with `lab.hash` = SHA-256 of `lab.prev`, a newline and the body. The first `lab.prev` is 64 zeros. Clearing `/audit` does not restart the chain.

The event types and what they answer: [docs/incident-reporting.md](../docs/incident-reporting.md).
