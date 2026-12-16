<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# anchor-store

The write-once store for the audit chain heads ([ADR-0017](../docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)). **Trust zone:** audit. Port 8187. The same in every profile.

Every 2 seconds it pulls `GET /audit/head` from agent-app, payments-mcp-server and approval-service with its own token (`audit:head`, which no other client holds), and appends each head that moves its chain forward to `/data/heads.jsonl`, on its own volume. It never rewrites a line: an unchanged head, an older one, or the same sequence number with another hash is refused.

| Endpoint | Token | Caller |
|---|---|---|
| `GET /heads` | `aud=anchor-store`, `anchor:read` | The audit verifier: the latest anchored head of every chain |
| Anything else | Refused | |

It shares a network only with Keycloak and the three services it pulls from, and none with OTel, where Loki runs: whoever controls the log backend can't reach it. In the lab "write-once" is this service's own behaviour on a volume of the same host; a real deployment needs separate administrators or an external timestamp or sealing service.
