// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.security;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.function.Supplier;

/**
 * The bearer token of the MCP request being served, for the length of one tool call. Only the vulnerable profile's
 * downstream credentials forward it (token passthrough, A3); audit events name who sent it (actor). The application
 * layer never sees the token.
 */
public final class CallerToken {

	private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();
	private static final JsonMapper JSON = JsonMapper.builder().build();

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

	/**
	 * The caller's client ID and token ID ("agent-app/jti"), from a bearer token the resource server has already
	 * validated: for audit events (scaffold spec §7.8). null if there is no readable token.
	 */
	public static String actor(String authorizationHeader) {
		if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
			return null;
		}
		String[] parts = authorizationHeader.substring(7).split("\\.");
		if (parts.length < 2) {
			return null;
		}
		try {
			JsonNode claims = JSON.readTree(java.util.Base64.getUrlDecoder().decode(parts[1]));
			String client = claims.has("azp") ? claims.get("azp").asString() : claims.path("client_id").asString(null);
			return client + "/" + claims.path("jti").asString("no-jti");
		}
		catch (RuntimeException e) {
			return null;
		}
	}

	/** The Authorization header as received, or null outside a tool call. */
	public static String current() {
		return CURRENT.get();
	}
}
