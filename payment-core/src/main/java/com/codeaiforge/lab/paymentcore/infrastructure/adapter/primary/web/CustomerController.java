// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.paymentcore.application.port.primary.CustomerQueries;
import com.codeaiforge.lab.paymentcore.domain.entity.Customer;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
public class CustomerController {

	private final CustomerQueries queries;

	public CustomerController(CustomerQueries queries) {
		this.queries = queries;
	}

	@GetMapping("/customers/{customerId}")
	public Customer customer(@PathVariable String customerId) {
		return queries.customer(customerId);
	}

	@GetMapping("/transactions")
	public List<Transaction> transactions(@RequestParam String customerId, @RequestParam(required = false) Instant from,
			@RequestParam(required = false) Instant to) {
		return queries.transactions(customerId, from, to);
	}

	@GetMapping("/transactions/{transactionId}")
	public Transaction transaction(@PathVariable String transactionId) {
		return queries.transaction(transactionId);
	}
}
