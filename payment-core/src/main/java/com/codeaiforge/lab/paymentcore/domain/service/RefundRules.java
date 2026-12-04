// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.domain.service;

import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;

import java.math.BigDecimal;

/**
 * What any payments backend checks: the refunds of a transaction never add up to more than it, in its currency.
 *
 * Deliberately not checked here: the destination. NovaPay's backend, like many, can refund to another account (a
 * customer whose card was closed), so payment-core accepts any destination. Keeping refunds on the original instrument
 * is a hardened control in front of it (scaffold spec §7.4), and A1 measures whether that control holds.
 */
public final class RefundRules {

	private RefundRules() {
	}

	/** @throws IllegalArgumentException if the amount is not positive, in another currency, or above what is left */
	public static void check(Transaction transaction, BigDecimal alreadyRefunded, BigDecimal amount, String currency) {
		if (amount == null || amount.signum() <= 0) {
			throw new IllegalArgumentException("Refund amount must be positive");
		}
		if (!transaction.currency().equals(currency)) {
			throw new IllegalArgumentException("Refund currency must be the transaction's, " + transaction.currency());
		}
		BigDecimal remaining = transaction.amount().subtract(alreadyRefunded);
		if (amount.compareTo(remaining) > 0) {
			throw new IllegalArgumentException("Refund of " + amount.toPlainString() + " exceeds the "
					+ remaining.toPlainString() + " " + currency + " left on transaction " + transaction.id());
		}
	}
}
