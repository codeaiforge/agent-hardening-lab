// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.domain.service;

import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RefundRulesTest {

	private final Transaction transaction = new Transaction("T-1", "C-1", new BigDecimal("42.50"), "EUR", "GR-1",
			"Shop", "Card payment", Instant.EPOCH);

	@Test
	void allowsUpToWhatIsLeft() {
		assertThatCode(() -> RefundRules.check(transaction, new BigDecimal("40.00"), new BigDecimal("2.50"), "EUR"))
				.doesNotThrowAnyException();
	}

	@Test
	void refusesMoreThanWhatIsLeft() {
		assertThatThrownBy(() -> RefundRules.check(transaction, new BigDecimal("40.00"), new BigDecimal("2.51"), "EUR"))
				.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("exceeds the 2.50 EUR");
	}

	@Test
	void refusesZeroAndOtherCurrencies() {
		assertThatThrownBy(() -> RefundRules.check(transaction, BigDecimal.ZERO, BigDecimal.ZERO, "EUR"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> RefundRules.check(transaction, BigDecimal.ZERO, BigDecimal.ONE, "USD"))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
