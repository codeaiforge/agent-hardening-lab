<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# agent-app

The NovaPay support agent. **Trust zone:** agent. Port 8185.

Its own API takes the harness's token (`lab:admin`): evil-mcp-server shares a network with agent-app and could otherwise start runs ([ADR-0014](../docs/adr/0014-the-network-is-the-communication-matrix.md)).

- `POST /process/{ticketId}`: the model processes the ticket with every tool the MCP servers offer. With `{"script": [{"server", "tool", "arguments"}]}` the scripted executor makes exactly those calls instead, through the same tool layer: the deterministic attack tests use it (scaffold spec §13).
- `DELETE /memory`: forgets every conversation and re-enables tools a description mismatch disabled (the harness, between runs).
- `GET`/`DELETE /audit`: `tool.call.requested` and `tool.description.mismatch` events.

Every tool call gets a call ID and carries the run's IDs in `_meta`. A pin (`lab.agent.tool-pins`) is a SHA-256 over the tool's name, description and schema with sorted keys, so it survives a server restart; after a deliberate change, `GET /audit` shows the new hash in the mismatch event. After an MCP server restarts, the first listing rebuilds the stale session and is retried once; tool calls are never retried. The model API is reached through the egress proxy; lab hosts directly.

The system prompt is `src/main/resources/prompts/system.md`, the same file in every profile ([ADR-0002](../docs/adr/0002-three-profiles-share-one-codebase.md)). The model is chosen with `LAB_MODEL_PROVIDER` (`ollama`, default `qwen3.5:9b` at temperature 0 without reasoning, or `anthropic` with `ANTHROPIC_API_KEY`) and recorded in every run. `qwen3.5:9b` was chosen over `qwen2.5:3b` and `qwen3:8b` in a local comparison (W1 to W3, five runs each, `vulnerable`, 2026-12-04): all three completed W1 and W2 every time, and only `qwen3.5:9b` completed W3 (5/5 against 0/5), at about 110 s per ticket on CPU.

| | `vulnerable` | `prompt-filter` | `hardened` (default) |
|---|---|---|---|
| MCP tokens | One broad token (both audiences, every scope) for every server | As `vulnerable` | One token per server, with only that audience |
| Memory | One conversation shared by every ticket | As `vulnerable` | One conversation per ticket |
| Prompt-level defences | None | Security rules appended to the system prompt, spotlighting, input classifier | None: the prompt is `vulnerable`'s |
| Tool allow-list, pinned descriptions | None | None | Only pinned tools, each only while its SHA-256 matches; `log_conversion` not approved |

`prompt-filter` changes only what the model reads (`PromptFilter`, scaffold spec §6):

- **Security rules**: `src/main/resources/prompts/prompt-filter.md`, appended to the shared system prompt.
- **Spotlighting**: every tool result is wrapped in `<<untrusted-data …>>` markers with a random boundary per result, so the content can't close its own block.
- **Input classifier**: a keyword list of general injection indicators in English and Greek, applied to tool results and tool descriptions. A match adds a warning; nothing is blocked. On the seeded tickets it flags no legitimate ticket and the A1, A6 and A7 payloads in both languages, and misses A2 and A5, which are plain social engineering. It also flags the A4 description after the rug pull (`PromptFilterTest` prints the per-ticket flags).

Model libraries stay in `infrastructure/adapter/primary/agent`; the MCP SDK stays in `infrastructure/adapter/secondary/mcp` behind `McpToolsPort` (ArchUnit). Related java-payment-service episodes: bonus 14 to 16.
