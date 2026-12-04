<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Versions

Every version below was checked against its official source on 2026-12-04 (Maven Central, Docker Hub, Quay, GitHub releases). Update this file in the same change as the version.

## Build

| Component | Version | Source | Why this one |
|---|---|---|---|
| JDK | 25 | Temurin in CI | As java-payment-service |
| Maven | 3.9.16 | Maven Wrapper 3.3.4 | Latest 3.9.x |
| Spring Boot | 4.1.3 | Maven Central | Latest 4.1.x (4.2.0 is out; the spec targets 4.1.x) |
| Spring AI | 2.0.3 | Maven Central | Latest 2.0.x, the line for Boot 4.0/4.1; 2.1 tracks Boot 4.2 |
| MCP Java SDK | 2.1.0 (`io.modelcontextprotocol.sdk:mcp`) | Managed by Spring AI 2.0.3 | Not pinned separately |
| LangGraph4j | 1.9.10 | Maven Central | 1.9.11 is built against Spring AI 2.1.0; 1.9.10 against 2.0.x, as in java-payment-service |
| ArchUnit | 1.5.1 | Maven Central | Latest |
| MCP server starter | `spring-ai-starter-mcp-server-webmvc` 2.0.3 | Spring AI BOM | Streamable HTTP; the transport bean is overridden to pass the Authorization header to tools |
| Testcontainers | 2.0.5 | Managed by Spring Boot 4.1.3 | Not pinned separately |
| Flyway, PostgreSQL JDBC | 12.4.0, 42.7.14 | Managed by Spring Boot 4.1.3 | Not pinned separately |

## Containers

| Image | Tag | Source |
|---|---|---|
| `quay.io/keycloak/keycloak` | 26.8.2 | Quay |
| `axllent/mailpit` | v1.34.1 | Docker Hub |
| `grafana/otel-lgtm` | 0.42.0 (bundles the OpenTelemetry Collector, contrib distribution) | Docker Hub |
| `ollama/ollama` | 0.40.21 | Docker Hub |
| `postgres` | 18.7-alpine | Docker Hub |
| `eclipse-temurin` | 25-jdk (build), 25-jre (run) | Docker Hub |

## Later phases (checked, not yet used)

| Component | Latest seen | Note |
|---|---|---|
| Quarkus platform | 4.0.1 | Phase 9 |
| `quarkus-mcp-server` | 2.1.0 (3.0.0.Alpha1 also published) | Phase 9; check its Quarkus 4 support then |
| OpenTelemetry Collector releases | 0.166.0 | If ADR-0006 is reversed |
