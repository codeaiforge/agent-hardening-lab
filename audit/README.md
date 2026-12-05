<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# audit

Structured audit events with a correlation ID per ticket run (scaffold spec §7.8). A Spring Boot auto-configuration used by payments-mcp-server, approval-service and agent-app.

- `AuditEvent`: type, UTC timestamp, correlation, ticket, call and approval IDs, actor (client ID and token `jti`), tool, parameters, decision, rule and reason. Personal data and free text (`to`, `destination`, `subject`, `body`, `details`, `reason`) are replaced by the first 12 hex digits of their SHA-256.
- `AuditLog`: writes each event on logger `audit` (structured, so it reaches the log backend with its fields) and keeps the latest 10 000 for `GET /audit` (`?correlationId=`) and `DELETE /audit`, which the harness uses for T1. Each service secures them (`lab:admin`).

The event types and what they answer: [docs/incident-reporting.md](../docs/incident-reporting.md).
