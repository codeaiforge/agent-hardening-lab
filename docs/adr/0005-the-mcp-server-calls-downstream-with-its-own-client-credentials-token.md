<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0005: payments-mcp-server calls downstream services with its own client-credentials token

- **Status**: Proposed
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner) — to confirm
- **Trace**: scaffold spec §5.8, §7.3 ("choose and document the choice"); A3

## Context

In `hardened` the MCP server must not forward the token agent-app sent it (token passthrough, A3).
It must call ticket-service, payment-core and approval-service with a token whose audience is that service.
The scaffold specification allows client credentials or token exchange and asks for the choice to be recorded.
Keycloak issues every token; audiences must differ per callee.

## Decision

We will use the **client-credentials grant**: payments-mcp-server authenticates as itself and requests, per callee, the optional scope that sets the audience plus the scopes it needs, for example `scope=aud-payment-core payments:read refunds:request`.

- The realm defines one optional client scope `aud-<service>` per resource server, carrying an audience mapper. A client can only request the scopes the communication matrix grants it (`fullScopeAllowed: false`).
- Tokens live at most 5 minutes (`accessTokenLifespan: 300`).
- The end customer's identity is not carried in the token. It is carried by the server-side plan (ADR-0001), which binds every call to the ticket's customer from trusted metadata.

## Options Considered

- **Option A — client credentials, audience by optional scope** (chosen): standard in every OAuth 2 server; no user session to delegate; the MCP server's own permissions are exactly the matrix row.
- **Option B — OAuth 2.0 Token Exchange (RFC 8693)**: keeps the original subject and actor in the downstream token, which is better for audit. Keycloak's standard token exchange supports it, but it needs per-client exchange permissions and a user-facing token the lab does not otherwise have.
- **Option C — token passthrough**: the `vulnerable` profile's behaviour, kept there on purpose.

## Consequences

- payment-core cannot tell which customer a refund is for from the token; it trusts the MCP server's request and the approval. That is a confused-deputy surface the policy and approval gate must close, and it is stated in the threat model.
- Switching to token exchange later changes only the MCP server's HTTP client configuration and the realm, not the domain.
