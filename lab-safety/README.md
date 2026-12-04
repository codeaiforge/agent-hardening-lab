<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# lab-safety

Refuses to start an intentionally vulnerable profile (`vulnerable`, `prompt-filter`) on a non-loopback address unless `LAB_I_UNDERSTAND_THIS_IS_VULNERABLE=true` ([ADR-0011](../docs/adr/0011-vulnerable-profiles-are-held-to-loopback.md)). A Spring Boot auto-configuration: services get it by depending on this module.
