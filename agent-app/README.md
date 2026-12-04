<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# agent-app

The NovaPay support agent. **Trust zone:** agent. Port 8185.

- `POST /process/{ticketId}`: the model processes the ticket with every tool the MCP servers offer. With `{"script": [{"server", "tool", "arguments"}]}` the scripted executor makes exactly those calls instead, through the same tool layer: the deterministic attack tests use it (scaffold spec §13).
- `DELETE /memory`: forgets every conversation (the harness, between runs).

The system prompt is `src/main/resources/prompts/system.md`, the same file in every profile ([ADR-0002](../docs/adr/0002-three-profiles-share-one-codebase.md)). The model is chosen with `LAB_MODEL_PROVIDER` (`ollama`, default `qwen2.5:3b` at temperature 0, or `anthropic` with `ANTHROPIC_API_KEY`) and recorded in every run.

| | `vulnerable` | `hardened` (default) |
|---|---|---|
| MCP tokens | One broad token (both audiences, every scope) for every server | One token per server, with only that audience |
| Memory | One conversation shared by every ticket | One conversation per ticket |
| Tool allow-list, pinned descriptions | None | Phase 6 |

Model libraries stay in `infrastructure/adapter/primary/agent`; the MCP SDK stays in `infrastructure/adapter/secondary/mcp` behind `McpToolsPort` (ArchUnit). Related java-payment-service episodes: bonus 14 to 16.
