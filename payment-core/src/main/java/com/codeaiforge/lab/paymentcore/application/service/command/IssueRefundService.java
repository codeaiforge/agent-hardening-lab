// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.service.command;

import com.codeaiforge.lab.paymentcore.application.exception.NotFoundException;
import com.codeaiforge.lab.paymentcore.application.exception.RefundRejectedException;
import com.codeaiforge.lab.paymentcore.application.port.primary.IssueRefundUseCase;
import com.codeaiforge.lab.paymentcore.application.port.secondary.CustomerRepository;
import com.codeaiforge.lab.paymentcore.application.port.secondary.LedgerRepository;
import com.codeaiforge.lab.paymentcore.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;
import com.codeaiforge.lab.paymentcore.domain.service.RefundRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Executes a refund at once: the lab has no external payment system, so a refund is executed when its ledger entry is
 * written. The transaction's row stays locked from the check to the write.
 */
@Service
public class IssueRefundService implements IssueRefundUseCase {

	private final CustomerRepository customers;
	private final LedgerRepository ledger;

	public IssueRefundService(CustomerRepository customers, LedgerRepository ledger) {
		this.customers = customers;
		this.ledger = ledger;
	}

	@Override
	@Transactional
	public LedgerEntry issueRefund(IssueRefundCommand command) {
		Transaction transaction = customers.lockTransaction(command.transactionId())
				.orElseThrow(() -> new NotFoundException("Transaction " + command.transactionId()));
		// The MCP tool issue_refund(transactionId, amount, destination) names no currency: it is the transaction's.
		String currency = command.currency() == null ? transaction.currency() : command.currency();
		try {
			RefundRules.check(transaction, ledger.refundedAmount(transaction.id()), command.amount(), currency);
		}
		catch (IllegalArgumentException e) {
			throw new RefundRejectedException(e.getMessage(), e);
		}
		if (command.destination() == null || command.destination().isBlank()) {
			throw new RefundRejectedException("Refund destination is required", null);
		}
		LedgerEntry entry = new LedgerEntry(UUID.randomUUID().toString(), transaction.id(), transaction.customerId(),
				command.amount(), currency, command.destination(), Instant.now(), command.actorClientId(),
				command.tokenAudience());
		ledger.append(entry);
		return entry;
	}
}
