<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ticket-service

Support tickets. `GET /tickets/{id}` returns trusted `metadata` (ID, customer ID from the authenticated channel, category, transaction ID) and an `untrustedBody` written by the customer. **Trust zone:** core.

| Endpoint | Hardened (default) needs | Vulnerable accepts |
|---|---|---|
| `GET /tickets/{id}` | `aud=ticket-service`, `tickets:read` | Any realm token |

Served on <http://localhost:8182>, seeded from `scenarios/seed/tickets.json`. Communication-matrix row: `payments-mcp-server → ticket-service`.
