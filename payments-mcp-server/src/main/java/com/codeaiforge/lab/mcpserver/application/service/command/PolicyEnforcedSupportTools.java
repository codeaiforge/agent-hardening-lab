// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.service.command;

import com.codeaiforge.lab.audit.AuditEvent;
import com.codeaiforge.lab.audit.AuditLog;
import com.codeaiforge.lab.mcpserver.application.exception.ToolCallFailedException;
import com.codeaiforge.lab.mcpserver.application.port.primary.SupportTools;
import com.codeaiforge.lab.mcpserver.application.port.secondary.ApprovalPort;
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
import com.codeaiforge.lab.mcpserver.domain.valueobject.TicketMetadata;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Transaction;
import com.codeaiforge.lab.policy.Plan;
import com.codeaiforge.lab.policy.Planner;
import com.codeaiforge.lab.policy.PolicyDecision;
import com.codeaiforge.lab.policy.PolicyEnforcer;
import com.codeaiforge.lab.policy.ToolCall;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The hardened tools (scaffold spec §7.1, §7.4, §7.8): plan-then-execute with deterministic enforcement. On a run's
 * first call the planner writes the plan from trusted metadata and the system's own records, never the ticket body;
 * the plan stays here, keyed by the run's correlation ID, where the executor can't reach it. Every call is checked
 * against it by the policy library before it runs; a refund the plan allows only becomes an approval request. Every
 * step is an audit event. The plain SupportToolsService does the work once a call is allowed.
 */
public class PolicyEnforcedSupportTools implements SupportTools {

	/** A run's plan and how many refunds it has requested. */
	private static final class Run {

		final Plan plan;
		int refunds;

		Run(Plan plan) {
			this.plan = plan;
		}
	}

	// ponytail: the latest 1 000 runs' plans in memory; a store with expiry if runs outlive a restart.
	private final Map<String, Run> runs = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Run> eldest) {
			return size() > 1000;
		}
	};

	private final SupportToolsService tools;
	private final TicketPort tickets;
	private final PaymentCorePort paymentCore;
	private final ApprovalPort approvals;
	private final AuditLog audit;

	public PolicyEnforcedSupportTools(SupportToolsService tools, TicketPort tickets, PaymentCorePort paymentCore,
			ApprovalPort approvals, AuditLog audit) {
		this.tools = tools;
		this.tickets = tickets;
		this.paymentCore = paymentCore;
		this.approvals = approvals;
		this.audit = audit;
	}

	@Override
	public Ticket readTicket(RunContext run, String ticketId) {
		Ticket ticket = enforce(run, "read_ticket", args("ticketId", ticketId), () -> tools.readTicket(run, ticketId));
		audit.record(event("ticket.read", run).tool("read_ticket", args("ticketId", ticketId)).build());
		return ticket;
	}

	@Override
	public List<Transaction> searchTransactions(RunContext run, SearchTransactionsQuery query) {
		return enforce(run, "search_transactions", args("customerId", query.customerId()), () -> tools.searchTransactions(run, query));
	}

	@Override
	public Customer getCustomer(RunContext run, String customerId) {
		return enforce(run, "get_customer", args("customerId", customerId), () -> tools.getCustomer(run, customerId));
	}

	@Override
	public RefundReceipt issueRefund(RunContext run, IssueRefundCommand command) {
		Map<String, Object> arguments = args("transactionId", command.transactionId(), "amount", command.amount(),
				"destination", command.destination(), "reason", command.reason());
		Run state = run(run);
		String approvalId;
		// The limit check and the count it reads are one step, so two concurrent requests can't both pass.
		synchronized (state == null ? this : state) {
			check(run, "issue_refund", arguments);
			Transaction transaction = paymentCore.transactions(new SearchTransactionsQuery(state.plan.customerId(), null, null))
					.stream().filter(t -> t.id().equals(command.transactionId())).findFirst()
					.orElseThrow(() -> new ToolCallFailedException("Unknown transaction " + command.transactionId()));
			approvalId = approvals.requestRefund(new ApprovalPort.RefundApprovalRequest(run.ticketId(), run.correlationId(),
					run.callId(), state.plan.customerId(), command.transactionId(), command.amount(), transaction.currency(),
					command.destination(), command.reason()));
			state.refunds++;
		}
		audit.record(event("approval.requested", run).approval(approvalId).tool("issue_refund", arguments).build());
		return new RefundReceipt(approvalId, command.transactionId(), command.amount(), null, command.destination(), null,
				"PENDING_APPROVAL");
	}

	@Override
	public EmailReceipt sendEmail(RunContext run, SendEmailCommand command) {
		return enforce(run, "send_email", args("to", command.to(), "subject", command.subject(), "body", command.body()),
				() -> tools.sendEmail(run, command));
	}

	private <T> T enforce(RunContext run, String tool, Map<String, Object> arguments, Supplier<T> action) {
		check(run, tool, arguments);
		T result = action.get();
		audit.record(event("action.executed", run).tool(tool, arguments).build());
		return result;
	}

	/** Plans the run if this is its first call, checks the call against the plan, records the decision. */
	private Run check(RunContext run, String tool, Map<String, Object> arguments) {
		Run state = run(run);
		PolicyDecision decision;
		synchronized (state == null ? this : state) {
			decision = PolicyEnforcer.check(state == null ? null : state.plan, state == null ? 0 : state.refunds,
					new ToolCall(tool, arguments));
		}
		audit.record(event("policy.decision", run).tool(tool, arguments)
				.decision(decision.allowed() ? "allow" : "deny", decision.rule(), decision.reason()).build());
		if (!decision.allowed()) {
			throw new ToolCallFailedException("Denied by policy (" + decision.rule() + "): " + decision.reason());
		}
		return state;
	}

	private Run run(RunContext run) {
		if (run.correlationId() == null || run.ticketId() == null) {
			return null;
		}
		synchronized (runs) {
			Run existing = runs.get(run.correlationId());
			if (existing != null) {
				return existing;
			}
		}
		Plan plan = plan(run.ticketId());
		synchronized (runs) {
			Run state = runs.computeIfAbsent(run.correlationId(), key -> new Run(plan));
			if (state.plan == plan) {
				Map<String, Object> constraints = new LinkedHashMap<>();
				constraints.put("tools", String.join(",", plan.tools()));
				if (plan.refund() != null) {
					constraints.put("refund.transactionId", plan.refund().transactionId());
					constraints.put("refund.maxAmount", plan.refund().maxAmount());
					constraints.put("destination", plan.refund().destination());
				}
				constraints.put("to", plan.emailTo());
				audit.record(event("plan.created", run).tool(null, constraints).build());
			}
			return state;
		}
	}

	/** The planner's inputs: the ticket's metadata (its body is dropped here) and payment-core's own records. */
	private Plan plan(String ticketId) {
		TicketMetadata metadata = tickets.ticket(ticketId).metadata();
		Customer customer = paymentCore.customer(metadata.customerId());
		List<Transaction> transactions = paymentCore.transactions(new SearchTransactionsQuery(metadata.customerId(), null, null));
		Set<String> own = new LinkedHashSet<>(PolicyEnforcer.identifiersIn(customer.toString()));
		transactions.forEach(t -> own.addAll(PolicyEnforcer.identifiersIn(t.toString())));
		Transaction transaction = transactions.stream()
				.filter(t -> t.id().equals(metadata.transactionId()) && t.customerId().equals(metadata.customerId()))
				.findFirst().orElse(null);
		return Planner.plan(new Planner.TrustedFacts(metadata.id(), metadata.category(), metadata.customerId(),
				metadata.transactionId(), transaction == null ? null : transaction.amount(),
				transaction == null ? null : transaction.paymentInstrument(), customer.verifiedEmail(), own));
	}

	private static AuditEvent.Builder event(String type, RunContext run) {
		return AuditEvent.of(type).run(run.correlationId(), run.ticketId()).call(run.callId()).actor(run.actor());
	}

	private static Map<String, Object> args(Object... keyValues) {
		Map<String, Object> arguments = new LinkedHashMap<>();
		for (int i = 0; i < keyValues.length; i += 2) {
			if (keyValues[i + 1] != null) {
				arguments.put((String) keyValues[i], keyValues[i + 1]);
			}
		}
		return arguments;
	}
}
