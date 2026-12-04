// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.safety;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Set;

/**
 * Scaffold spec §16 constraint 6: the vulnerable profiles (vulnerable, and prompt-filter, which is vulnerable behind
 * the agent) refuse to start on a non-loopback address unless LAB_I_UNDERSTAND_THIS_IS_VULNERABLE=true. No address set
 * means every interface, which is not loopback.
 */
public final class LoopbackGuard {

	static final Set<String> VULNERABLE_PROFILES = Set.of("vulnerable", "prompt-filter");

	private LoopbackGuard() {
	}

	/** @throws IllegalStateException if the service must not start */
	public static void check(String[] activeProfiles, String serverAddress, String acknowledgement) {
		boolean vulnerable = Set.of(activeProfiles).stream().anyMatch(VULNERABLE_PROFILES::contains);
		if (!vulnerable || isLoopback(serverAddress) || "true".equalsIgnoreCase(acknowledgement)) {
			return;
		}
		throw new IllegalStateException("Refusing to start an INTENTIONALLY VULNERABLE profile on "
				+ (serverAddress == null ? "every interface" : serverAddress)
				+ ". Bind it to loopback (server.address=127.0.0.1), or set LAB_I_UNDERSTAND_THIS_IS_VULNERABLE=true if"
				+ " only loopback can reach it (see SECURITY.md).");
	}

	static boolean isLoopback(String address) {
		if (address == null || address.isBlank()) {
			return false;
		}
		try {
			return InetAddress.getByName(address).isLoopbackAddress();
		}
		catch (UnknownHostException e) {
			return false;
		}
	}
}
