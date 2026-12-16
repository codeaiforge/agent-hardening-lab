<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Compliance map

> **This is a mapping aid, not a compliance determination.** It shows which controls in this lab relate to which requirements. It does not say that the lab, or any system built like it, complies with any law or standard. See [DISCLAIMER.md](DISCLAIMER.md).

**Status:** skeleton (phase 1). The map is written in phase 8, once each control has evidence in the repository. Every article number is verified against EUR-Lex before it is published; until then it reads *To be confirmed from an official source*.

| Control | Evidence in this repository | Reference |
|---|---|---|
| Plan-then-execute with deterministic enforcement | *Phase 6* | *To be confirmed from an official source* |
| Identity and least privilege, no token passthrough | [realm-novapay.json](infra/keycloak/realm-novapay.json), [ADR-0005](docs/adr/0005-the-mcp-server-calls-downstream-with-its-own-client-credentials-token.md) | *To be confirmed from an official source* |
| Action gates and human approval | *Phase 6* | *To be confirmed from an official source* |
| Tool and MCP governance | *Phase 6* | *To be confirmed from an official source* |
| Egress control | *Phase 6* | *To be confirmed from an official source* |
| Memory isolation | *Phase 6* | *To be confirmed from an official source* |
| Audit logging and its integrity | *Phase 6*; integrity in phase 8 ([ADR-0017](docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)) | *To be confirmed from an official source* |
| Output validation | *Phase 6* | *To be confirmed from an official source* |
