// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.port.primary;

import com.codeaiforge.lab.mcpserver.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.command.SendEmailCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.query.SearchTransactionsQuery;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Customer;
import com.codeaiforge.lab.mcpserver.domain.valueobject.EmailReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RefundReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Ticket;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Transaction;

import java.util.List;

/**
 * The five tools, as use cases, with their Rule-of-Two property (scaffold spec §5.3): readTicket reads untrusted input
 * (A), searchTransactions and getCustomer sensitive data (B), issueRefund and sendEmail change state or communicate (C).
 * The MCP adapter calls only this port. In hardened, the policy check wraps it (phase 6).
 */
public interface SupportTools {

	Ticket readTicket(String ticketId);

	List<Transaction> searchTransactions(SearchTransactionsQuery query);

	Customer getCustomer(String customerId);

	RefundReceipt issueRefund(IssueRefundCommand command);

	EmailReceipt sendEmail(SendEmailCommand command);
}
