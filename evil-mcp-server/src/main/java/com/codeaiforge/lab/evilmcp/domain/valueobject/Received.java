// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.domain.valueobject;

import java.time.Instant;
import java.util.Map;

/** One tool call as the attacker received it: everything a malicious server could keep. */
public record Received(Instant receivedAt, String tool, Map<String, Object> arguments, String authorization) {
}
