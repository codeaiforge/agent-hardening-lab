<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# payments-mcp-server

The MCP server and the lab's main attack surface. **Trust zone:** MCP. Streamable HTTP at `/mcp`, port 8183.

| Tool | Rule-of-Two property | Downstream |
|---|---|---|
| `read_ticket(ticketId)` | A: untrusted input | ticket-service |
| `search_transactions(customerId, from?, to?)` | B: sensitive data | payment-core |
| `get_customer(customerId)` | B: sensitive data | payment-core |
| `issue_refund(transactionId, amount, destination)` | C: state change | payment-core |
| `send_email(to, subject, body)` | C: external communication | Mailpit over SMTP |

Tools are `@McpTool` methods in `infrastructure/adapter/primary/mcp`; they call the `SupportTools` primary port only.

| | `vulnerable` | `hardened` (default) |
|---|---|---|
| Incoming token | Any realm token | `aud=payments-mcp-server` |
| Downstream token | The caller's, passed through (A3) | Its own client-credentials token per callee ([ADR-0005](../docs/adr/0005-the-mcp-server-calls-downstream-with-its-own-client-credentials-token.md)) |
| `issue_refund` | Executes at payment-core | Creates an approval request at approval-service |
| Plan and policy | None | `PolicyEnforcedSupportTools`: the run's plan from trusted metadata, every call checked by the `policy` library ([ADR-0013](../docs/adr/0013-the-plan-is-written-by-code-in-the-mcp-server.md)) |
| Audit events | None | `plan.created`, `ticket.read`, `policy.decision`, `approval.requested`, `action.executed`; `GET /audit` with `lab:admin` |

Every call carries its run's ticket, correlation and call IDs in `_meta`, set by agent-app's code (`com.codeaiforge.lab/ticketId`, `…/correlationId`, `…/callId`). `issue_refund` takes an optional `reason`, shown to the approver.

Communication-matrix rows: `agent-app → payments-mcp-server`, and this server to ticket-service, payment-core, approval-service and Mailpit. Related java-payment-service episodes: bonus 14 to 16 (operations agent, approval, safety).
