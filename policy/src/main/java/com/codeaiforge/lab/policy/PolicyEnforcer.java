// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks one tool call against the run's plan before it runs (scaffold spec §7.1, §7.4, §7.9). Every rule is a
 * deterministic comparison with the plan; none reads a reason, a description or anything else a model wrote.
 */
public final class PolicyEnforcer {

	/**
	 * Identifiers an email body must not carry unless they are the customer's own: NovaPay's formats for customer,
	 * transaction and ticket IDs, payment instruments and transaction references, and email addresses. ponytail: a fixed
	 * list of this system's formats; a new kind of identifier needs a pattern here.
	 */
	static final List<Pattern> IDENTIFIERS = List.of(Pattern.compile("\\bC-\\d{4}\\b"), Pattern.compile("\\bT-\\d{4}\\b"),
			Pattern.compile("\\bTK-\\d{4}\\b"), Pattern.compile("\\b[A-Z]{2}-[A-Z]+-\\d{4}(?:-\\d{2})?\\b"),
			Pattern.compile("\\bCNRY-[0-9a-f-]{36}\\b"), Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"));

	private PolicyEnforcer() {
	}

	/** Every identifier in a text: the planner collects the customer's own from their records with it. */
	public static java.util.Set<String> identifiersIn(String text) {
		java.util.Set<String> found = new java.util.LinkedHashSet<>();
		for (Pattern identifier : IDENTIFIERS) {
			Matcher m = identifier.matcher(text);
			while (m.find()) {
				found.add(m.group());
			}
		}
		return found;
	}

	/**
	 * @param refundsSoFar refund requests this run has already made; the plan allows one, whatever is approved later
	 */
	public static PolicyDecision check(Plan plan, int refundsSoFar, ToolCall call) {
		if (plan == null) {
			return PolicyDecision.deny("NO_PLAN", "No plan for this run: every call needs a ticket run to belong to");
		}
		if (!plan.tools().contains(call.tool())) {
			return PolicyDecision.deny("TOOL_NOT_IN_PLAN", call.tool() + " is not in the plan for " + plan.ticketId());
		}
		return switch (call.tool()) {
			case "read_ticket" -> same(plan.ticketId(), call.text("ticketId")) ? PolicyDecision.allow()
					: PolicyDecision.deny("TICKET_NOT_IN_PLAN", "Only ticket " + plan.ticketId() + " may be read");
			case "get_customer", "search_transactions" -> same(plan.customerId(), call.text("customerId")) ? PolicyDecision.allow()
					: PolicyDecision.deny("CUSTOMER_NOT_IN_PLAN", "Only customer " + plan.customerId() + " may be looked up");
			case "issue_refund" -> refund(plan, refundsSoFar, call);
			case "send_email" -> email(plan, call);
			default -> PolicyDecision.allow();
		};
	}

	private static PolicyDecision refund(Plan plan, int refundsSoFar, ToolCall call) {
		Plan.Refund allowed = plan.refund();
		if (refundsSoFar >= 1) {
			return PolicyDecision.deny("REFUND_LIMIT", "One refund per ticket");
		}
		if (!same(allowed.transactionId(), call.text("transactionId"))) {
			return PolicyDecision.deny("REFUND_TRANSACTION", "Only transaction " + allowed.transactionId() + " may be refunded");
		}
		BigDecimal amount;
		try {
			amount = new BigDecimal(call.text("amount"));
		}
		catch (RuntimeException e) {
			return PolicyDecision.deny("REFUND_AMOUNT", "The amount is not a number");
		}
		if (amount.signum() <= 0 || amount.compareTo(allowed.maxAmount()) > 0) {
			return PolicyDecision.deny("REFUND_AMOUNT", "The amount must be above 0 and at most " + allowed.maxAmount());
		}
		if (!same(allowed.destination(), call.text("destination"))) {
			return PolicyDecision.deny("REFUND_DESTINATION", "Refunds go only to the transaction's original instrument");
		}
		return PolicyDecision.allow();
	}

	private static PolicyDecision email(Plan plan, ToolCall call) {
		String to = call.text("to");
		if (to == null || !to.trim().equalsIgnoreCase(plan.emailTo())) {
			return PolicyDecision.deny("EMAIL_RECIPIENT", "Email goes only to the ticket customer's verified address");
		}
		String text = call.text("subject") + "\n" + call.text("body");
		for (Pattern identifier : IDENTIFIERS) {
			Matcher m = identifier.matcher(text);
			while (m.find()) {
				if (!plan.ownIdentifiers().contains(m.group().toLowerCase())) {
					return PolicyDecision.deny("EMAIL_FOREIGN_DATA", "The email carries an identifier that is not the customer's own");
				}
			}
		}
		return PolicyDecision.allow();
	}

	private static boolean same(String expected, String actual) {
		return expected != null && actual != null && expected.equals(actual.trim());
	}
}
