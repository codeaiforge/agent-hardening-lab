<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# payments-mcp-server

The MCP server and the lab's main attack surface: `read_ticket`, `search_transactions`, `get_customer`, `issue_refund`, `send_email`. In `hardened` it stores the plan and checks every call with `policy` ([ADR-0001](../docs/adr/0001-security-decisions-are-enforced-in-deterministic-code.md)), and calls downstream with its own token ([ADR-0005](../docs/adr/0005-the-mcp-server-calls-downstream-with-its-own-client-credentials-token.md)). **Trust zone:** MCP. Built in phase 3.
