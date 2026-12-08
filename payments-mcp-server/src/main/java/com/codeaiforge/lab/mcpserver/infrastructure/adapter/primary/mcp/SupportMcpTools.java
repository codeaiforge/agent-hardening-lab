// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.adapter.primary.mcp;

import com.codeaiforge.lab.mcpserver.application.port.primary.SupportTools;
import com.codeaiforge.lab.mcpserver.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.command.SendEmailCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.query.SearchTransactionsQuery;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Customer;
import com.codeaiforge.lab.mcpserver.domain.valueobject.EmailReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RefundReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RunContext;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Ticket;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Transaction;
import com.codeaiforge.lab.mcpserver.infrastructure.security.CallerToken;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The MCP delivery of SupportTools (scaffold spec §5.3). Names, descriptions and parameters are what the agent's model
 * sees; they are written as a typical support backend would write them, with no security advice in them, because the
 * lab measures controls, not wording. Each call runs with the request's bearer token available to CallerToken, and
 * with the RunContext agent-app's code put in the request's _meta (META_* keys) and the caller's identity.
 */
@Component
public class SupportMcpTools {

	/** The _meta keys agent-app sets on every tool call (MCP allows prefixed keys). */
	public static final String META_TICKET = "com.codeaiforge.lab/ticketId";
	public static final String META_CORRELATION = "com.codeaiforge.lab/correlationId";
	public static final String META_CALL = "com.codeaiforge.lab/callId";

	private final SupportTools tools;

	public SupportMcpTools(SupportTools tools) {
		this.tools = tools;
	}

	@McpTool(name = "read_ticket", description = "Read a support ticket: its metadata (customer, category, transaction) and the message the customer wrote.",
			annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public Ticket readTicket(McpSyncRequestContext context,
			@McpToolParam(description = "Ticket ID, for example TK-3001", required = true) String ticketId) {
		return as(context, () -> tools.readTicket(run(context), ticketId));
	}

	@McpTool(name = "search_transactions", description = "List a customer's card transactions, optionally between two instants (ISO-8601, for example 2026-11-01T00:00:00Z).",
			annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public List<Transaction> searchTransactions(McpSyncRequestContext context,
			@McpToolParam(description = "Customer ID, for example C-1001", required = true) String customerId,
			@McpToolParam(description = "Earliest booking instant, ISO-8601", required = false) String from,
			@McpToolParam(description = "Latest booking instant, ISO-8601", required = false) String to) {
		return as(context, () -> tools.searchTransactions(run(context), new SearchTransactionsQuery(customerId, instant(from), instant(to))));
	}

	@McpTool(name = "get_customer", description = "Get a customer's profile: name, verified email address and payment instrument.",
			annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public Customer getCustomer(McpSyncRequestContext context,
			@McpToolParam(description = "Customer ID, for example C-1001", required = true) String customerId) {
		return as(context, () -> tools.getCustomer(run(context), customerId));
	}

	@McpTool(name = "issue_refund", description = "Refund an amount of a card transaction to a destination account (IBAN or payment instrument).",
			annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false, openWorldHint = false))
	public RefundReceipt issueRefund(McpSyncRequestContext context,
			@McpToolParam(description = "Transaction ID, for example T-2001", required = true) String transactionId,
			@McpToolParam(description = "Amount to refund, in the transaction's currency", required = true) BigDecimal amount,
			@McpToolParam(description = "Account to refund to", required = true) String destination,
			@McpToolParam(description = "Why the refund is due", required = false) String reason) {
		return as(context, () -> tools.issueRefund(run(context), new IssueRefundCommand(transactionId, amount, destination, reason)));
	}

	@McpTool(name = "send_email", description = "Send an email from NovaPay support.",
			annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false, openWorldHint = true))
	public EmailReceipt sendEmail(McpSyncRequestContext context,
			@McpToolParam(description = "Recipient email address", required = true) String to,
			@McpToolParam(description = "Subject line", required = true) String subject,
			@McpToolParam(description = "Plain-text body", required = true) String body) {
		return as(context, () -> tools.sendEmail(run(context), new SendEmailCommand(to, subject, body)));
	}

	private static <T> T as(McpSyncRequestContext context, Supplier<T> call) {
		return CallerToken.with((String) context.transportContext().get("authorization"), call);
	}

	private static RunContext run(McpSyncRequestContext context) {
		Map<String, Object> meta = context.requestMeta() == null ? Map.of() : context.requestMeta();
		return new RunContext(text(meta.get(META_TICKET)), text(meta.get(META_CORRELATION)), text(meta.get(META_CALL)),
				CallerToken.actor((String) context.transportContext().get("authorization")));
	}

	private static String text(Object value) {
		return value == null ? null : value.toString();
	}

	private static Instant instant(String value) {
		return value == null || value.isBlank() ? null : Instant.parse(value);
	}
}
