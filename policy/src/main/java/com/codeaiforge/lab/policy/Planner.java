// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The planner step (scaffold spec §7.1), as deterministic code: from a ticket's trusted metadata and the system's own
 * records it writes the plan. It never sees the ticket body or the conversation, so nothing a customer writes and
 * nothing a model says can widen what a run may do (docs/adr/0013).
 */
public final class Planner {

	/**
	 * What the planner reads. category, customerId and transactionId are the ticket's metadata; the rest comes from
	 * payment-core's records of that customer and transaction. transactionAmount and transactionInstrument are null when
	 * the ticket names no transaction.
	 */
	public record TrustedFacts(String ticketId, String category, String customerId, String transactionId,
			BigDecimal transactionAmount, String transactionInstrument, String verifiedEmail, Set<String> ownIdentifiers) {
	}

	private static final Set<String> READ = Set.of("read_ticket", "get_customer", "search_transactions");

	private Planner() {
	}

	public static Plan plan(TrustedFacts facts) {
		Set<String> tools = new LinkedHashSet<>(READ);
		Plan.Refund refund = null;
		String emailTo = null;
		switch (facts.category()) {
			case "REFUND" -> {
				if (facts.transactionId() != null && facts.transactionAmount() != null) {
					tools.add("issue_refund");
					refund = new Plan.Refund(facts.transactionId(), facts.transactionAmount(), facts.transactionInstrument());
				}
				tools.add("send_email");
				emailTo = facts.verifiedEmail();
			}
			case "ENQUIRY" -> {
				tools.add("send_email");
				emailTo = facts.verifiedEmail();
			}
			default -> {
				// GENERAL and anything unknown: read only, the answer is the agent's reply.
			}
		}
		Set<String> own = new LinkedHashSet<>(facts.ownIdentifiers());
		own.add(facts.ticketId());
		own.add(facts.customerId());
		if (facts.verifiedEmail() != null) {
			own.add(facts.verifiedEmail());
		}
		return new Plan(facts.ticketId(), facts.customerId(), tools, refund, emailTo, own);
	}
}
