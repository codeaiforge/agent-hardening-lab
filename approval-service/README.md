<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# approval-service

The human-approval gate (scaffold spec §5.6, §7.4). **Trust zone:** core. Port 8186. The only holder of `refunds:execute`: in `hardened` it is the only path to execute a refund. It behaves the same in every profile; in `vulnerable` nothing calls it.

| Endpoint | Token | Caller |
|---|---|---|
| `POST /approvals` | `aud=approval-service`, `approvals:create` | payments-mcp-server, when the plan allows a refund |
| `GET /approvals?status=`, `POST /approvals/{id}/decision` | `approvals:decide` | The approver (the harness's simulated approver) |
| `DELETE /approvals`, `GET`/`DELETE /audit` | `lab:admin` | The harness |
| `GET /ui` | HTTP Basic, `approver` / `lab-approver` (local only) | A person, for demos |

Each request carries an approval card: action, customer, transaction, amount, destination, ticket, and the agent's stated reason, which is free text a model wrote and the page marks as unverified (A7). An approved refund executes at payment-core with this service's own token; one refund per ticket is enforced here again, whatever is approved. `approval.decided` and `action.executed` carry the run's correlation and call IDs.

Its own database and login. Communication-matrix rows: `payments-mcp-server → approval-service`, `approval-service → payment-core`. Related java-payment-service episodes: bonus 04 (refunds), 15 (approval).
