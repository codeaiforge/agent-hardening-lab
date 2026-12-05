<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Egress proxy

The lab's only way to the internet (scaffold spec §7.6, [ADR-0014](../../docs/adr/0014-the-network-is-the-communication-matrix.md)): Squid with `squid.conf`, allowing `CONNECT api.anthropic.com:443` for agent-app's model API and refusing everything else. Lab services reach each other directly over the networks of the communication matrix, which are internal and have no route out; agent-app reaches the proxy through JVM proxy settings in `docker-compose.yml`. Every request is logged on the container's standard output.

`infra/check-network-matrix.sh` checks the allow-list with a permitted and two refused `CONNECT`s from agent-app.
