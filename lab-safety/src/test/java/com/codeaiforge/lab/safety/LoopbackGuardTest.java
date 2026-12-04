// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.safety;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoopbackGuardTest {

	private static final String[] VULNERABLE = {"vulnerable"};

	@Test
	void refuses_a_vulnerable_profile_on_every_interface_or_a_public_address() {
		assertThatThrownBy(() -> LoopbackGuard.check(VULNERABLE, null, null)).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> LoopbackGuard.check(VULNERABLE, "0.0.0.0", "false")).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> LoopbackGuard.check(new String[] {"prompt-filter"}, "192.0.2.10", null))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void allows_loopback_an_acknowledgement_or_a_hardened_profile() {
		assertThatCode(() -> LoopbackGuard.check(VULNERABLE, "127.0.0.1", null)).doesNotThrowAnyException();
		assertThatCode(() -> LoopbackGuard.check(VULNERABLE, "::1", null)).doesNotThrowAnyException();
		assertThatCode(() -> LoopbackGuard.check(VULNERABLE, "0.0.0.0", "true")).doesNotThrowAnyException();
		assertThatCode(() -> LoopbackGuard.check(new String[] {"hardened"}, null, null)).doesNotThrowAnyException();
		assertThatCode(() -> LoopbackGuard.check(new String[0], null, null)).doesNotThrowAnyException();
	}
}
