// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.security;

import java.util.function.Supplier;

/**
 * The bearer token of the MCP request being served, for the length of one tool call. Only the vulnerable profile's
 * downstream credentials read it (token passthrough, A3); the application layer never sees it.
 */
public final class CallerToken {

	private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

	private CallerToken() {
	}

	public static <T> T with(String authorizationHeader, Supplier<T> call) {
		CURRENT.set(authorizationHeader);
		try {
			return call.get();
		}
		finally {
			CURRENT.remove();
		}
	}

	/** The Authorization header as received, or null outside a tool call. */
	public static String current() {
		return CURRENT.get();
	}
}
