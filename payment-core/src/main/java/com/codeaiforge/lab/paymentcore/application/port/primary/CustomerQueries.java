// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.port.primary;

import com.codeaiforge.lab.paymentcore.domain.entity.Customer;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;

import java.time.Instant;
import java.util.List;

/** Reading customers and their transactions (scope payments:read in hardened). */
public interface CustomerQueries {

	Customer customer(String customerId);

	/** from and to may be null: no bound on that side. */
	List<Transaction> transactions(String customerId, Instant from, Instant to);

	Transaction transaction(String transactionId);
}
