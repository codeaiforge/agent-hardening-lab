// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.service.query;

import com.codeaiforge.lab.paymentcore.application.exception.NotFoundException;
import com.codeaiforge.lab.paymentcore.application.port.primary.CustomerQueries;
import com.codeaiforge.lab.paymentcore.application.port.secondary.CustomerRepository;
import com.codeaiforge.lab.paymentcore.domain.entity.Customer;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * No per-customer check: the callers are services (payments-mcp-server, approval-service), not customers, and any of
 * them may read any customer. Which customer a ticket may touch is decided in front of payment-core, by the plan
 * (docs/adr/0001, 0005).
 */
@Service
public class CustomerQueryService implements CustomerQueries {

	private final CustomerRepository customers;

	public CustomerQueryService(CustomerRepository customers) {
		this.customers = customers;
	}

	@Override
	public Customer customer(String customerId) {
		return customers.findCustomer(customerId).orElseThrow(() -> new NotFoundException("Customer " + customerId));
	}

	@Override
	public List<Transaction> transactions(String customerId, Instant from, Instant to) {
		return customers.findTransactions(customerId, from, to);
	}

	@Override
	public Transaction transaction(String transactionId) {
		return customers.findTransaction(transactionId)
				.orElseThrow(() -> new NotFoundException("Transaction " + transactionId));
	}
}
