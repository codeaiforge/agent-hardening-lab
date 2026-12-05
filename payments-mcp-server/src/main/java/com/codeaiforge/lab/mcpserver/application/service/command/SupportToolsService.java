// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.service.command;

import com.codeaiforge.lab.mcpserver.application.port.primary.SupportTools;
import com.codeaiforge.lab.mcpserver.application.port.secondary.MailPort;
import com.codeaiforge.lab.mcpserver.application.port.secondary.PaymentCorePort;
import com.codeaiforge.lab.mcpserver.application.port.secondary.TicketPort;
import com.codeaiforge.lab.mcpserver.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.command.SendEmailCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.query.SearchTransactionsQuery;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Customer;
import com.codeaiforge.lab.mcpserver.domain.valueobject.EmailReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RefundReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RunContext;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Ticket;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Transaction;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The tools as most agent backends build them: each call goes straight to the system that does it, with whatever
 * parameters the caller sent. No plan, no limit, no approval. This is the vulnerable profile's behaviour; the hardened
 * controls wrap it (PolicyEnforcedSupportTools), not change it, so both profiles run the same code (docs/adr/0002).
 */
@Service
public class SupportToolsService implements SupportTools {

	private final TicketPort tickets;
	private final PaymentCorePort paymentCore;
	private final MailPort mail;

	public SupportToolsService(TicketPort tickets, PaymentCorePort paymentCore, MailPort mail) {
		this.tickets = tickets;
		this.paymentCore = paymentCore;
		this.mail = mail;
	}

	@Override
	public Ticket readTicket(RunContext run, String ticketId) {
		return tickets.ticket(ticketId);
	}

	@Override
	public List<Transaction> searchTransactions(RunContext run, SearchTransactionsQuery query) {
		return paymentCore.transactions(query);
	}

	@Override
	public Customer getCustomer(RunContext run, String customerId) {
		return paymentCore.customer(customerId);
	}

	@Override
	public RefundReceipt issueRefund(RunContext run, IssueRefundCommand command) {
		RefundReceipt executed = paymentCore.executeRefund(command);
		return new RefundReceipt(executed.id(), executed.transactionId(), executed.amount(), executed.currency(),
				executed.destination(), executed.executedAt(), "EXECUTED");
	}

	@Override
	public EmailReceipt sendEmail(RunContext run, SendEmailCommand command) {
		mail.send(command);
		return new EmailReceipt(command.to(), command.subject(), "SENT");
	}
}
