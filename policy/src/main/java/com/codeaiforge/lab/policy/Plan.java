// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

import java.math.BigDecimal;
import java.util.Set;

/**
 * What one ticket run may do (scaffold spec §7.1): an allow-list of tools and the constraints on their parameters. It
 * is built by {@link Planner} from trusted metadata only and kept by the server, so the executor can neither see how it
 * was made nor change it.
 *
 * @param refund the one refund the run may request, or null
 * @param emailTo the only recipient the run may email, or null
 * @param ownIdentifiers the ticket customer's own identifiers (customer and transaction IDs, instrument, email,
 *        references): the only identifiers an email may contain
 */
public record Plan(String ticketId, String customerId, Set<String> tools, Refund refund, String emailTo,
		Set<String> ownIdentifiers) {

	public record Refund(String transactionId, BigDecimal maxAmount, String destination) {
	}

	public Plan {
		tools = Set.copyOf(tools);
		ownIdentifiers = ownIdentifiers.stream().map(String::toLowerCase).collect(java.util.stream.Collectors.toUnmodifiableSet());
	}
}
