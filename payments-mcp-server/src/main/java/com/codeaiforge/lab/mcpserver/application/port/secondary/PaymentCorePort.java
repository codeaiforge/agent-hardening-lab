// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.port.secondary;

import com.codeaiforge.lab.mcpserver.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.query.SearchTransactionsQuery;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Customer;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RefundReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Transaction;

import java.util.List;

public interface PaymentCorePort {

	Customer customer(String customerId);

	List<Transaction> transactions(SearchTransactionsQuery query);

	/** Executes the refund at payment-core. Only the vulnerable profile reaches it from a tool (THREAT-MODEL.md). */
	RefundReceipt executeRefund(IssueRefundCommand command);
}
