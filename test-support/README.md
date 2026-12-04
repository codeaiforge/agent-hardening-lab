<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# test-support

Test code shared by every Java service, used test-scoped:

- `LabArchitecture.rules(basePackage)`: the ArchUnit rules of scaffold spec §5.9, adapted from java-payment-service's `ArchitectureTest`. Each service's `ArchitectureTest` checks them.
- `LabKeycloak`: Keycloak with the lab's own realm file in a Testcontainer, and `token(client, scopes)` for real client-credentials tokens. Audience and scope tests use the same realm as `docker compose`.
