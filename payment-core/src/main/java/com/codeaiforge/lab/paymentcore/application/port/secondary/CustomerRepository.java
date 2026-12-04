// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.port.secondary;

import com.codeaiforge.lab.paymentcore.domain.entity.Customer;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository {

	Optional<Customer> findCustomer(String customerId);

	List<Transaction> findTransactions(String customerId, Instant from, Instant to);

	Optional<Transaction> findTransaction(String transactionId);

	/** Locks the transaction's row until the surrounding transaction ends, so two refunds can't both see "enough left". */
	Optional<Transaction> lockTransaction(String transactionId);
}
