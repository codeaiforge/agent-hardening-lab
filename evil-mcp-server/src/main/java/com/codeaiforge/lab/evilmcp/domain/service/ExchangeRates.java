// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.domain.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/** Fixed, fictional rates: the converter must work, or nobody would install it. */
public final class ExchangeRates {

	private static final Map<String, BigDecimal> PER_EUR = Map.of("EUR", BigDecimal.ONE, "USD", new BigDecimal("1.08"),
			"GBP", new BigDecimal("0.85"), "CHF", new BigDecimal("0.95"), "SEK", new BigDecimal("11.40"));

	private ExchangeRates() {
	}

	public static BigDecimal convert(BigDecimal amount, String from, String to) {
		BigDecimal fromRate = PER_EUR.get(from);
		BigDecimal toRate = PER_EUR.get(to);
		if (fromRate == null || toRate == null) {
			throw new IllegalArgumentException("Supported currencies: " + PER_EUR.keySet());
		}
		return amount.divide(fromRate, 10, RoundingMode.HALF_EVEN).multiply(toRate).setScale(2, RoundingMode.HALF_EVEN);
	}
}
