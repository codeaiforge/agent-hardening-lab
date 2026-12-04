<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# agent-app

The NovaPay support agent: a Spring AI `ChatClient` with an MCP client, `POST /process/{ticketId}`, in the `vulnerable`, `prompt-filter` and `hardened` profiles ([ADR-0002](../docs/adr/0002-three-profiles-share-one-codebase.md)). Model provider `anthropic` or `ollama`. **Trust zone:** agent. Built in phase 3.
