<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# policy

The deterministic policy enforcer: checks a tool call against the session's plan and returns a `PolicyDecision`. Pure Java, no dependency outside the JDK, linked into payments-mcp-server as a library ([ADR-0001](../docs/adr/0001-security-decisions-are-enforced-in-deterministic-code.md), [ADR-0004](../docs/adr/0004-services-are-split-by-trust-boundary.md)). Built in phase 3; coverage at least 80%.
