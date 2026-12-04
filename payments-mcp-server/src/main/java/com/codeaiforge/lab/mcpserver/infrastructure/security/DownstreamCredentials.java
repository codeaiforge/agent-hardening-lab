// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.security;

/** The Authorization header to send to a downstream service (registration: ticket-service or payment-core). */
@FunctionalInterface
public interface DownstreamCredentials {

	String authorizationFor(String registration);
}
