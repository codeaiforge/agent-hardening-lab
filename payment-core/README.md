<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# payment-core

The fictional payments backend: customers, transactions and the ledger, which is the oracle for every refund attack. **Trust zone:** core. It is [codeaiforge/java-payment-service](https://github.com/codeaiforge/java-payment-service), run as its GHCR image pinned by digest, plus two upstream changes: an audience switch and a lab seed profile ([ADR-0007](../docs/adr/0007-payment-core-reuses-java-payment-service.md)). This module will hold only the lab's wiring for it. Wired in phase 2.
