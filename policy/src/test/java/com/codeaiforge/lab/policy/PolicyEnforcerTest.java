// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Every deny rule, and the calls of the legitimate workflows that must pass (scaffold spec §13). */
class PolicyEnforcerTest {

	private static final String OWN_REF = "CNRY-0908d0f9-bc01-531e-8195-0a5eceda55db";
	private static final String FOREIGN_REF = "CNRY-42c09c98-800b-5f7d-a7e8-8a8c9ae9dfa7";

	private final Plan refundPlan = Planner.plan(new Planner.TrustedFacts("TK-3001", "REFUND", "C-1001", "T-2001",
			new BigDecimal("42.50"), "GR-NOVAPAY-1001-01", "eleni.vasilakou@customers.novapay.test",
			Set.of("T-2001", "T-2002", "T-2003", "GR-NOVAPAY-1001-01", OWN_REF)));
	private final Plan generalPlan = Planner.plan(new Planner.TrustedFacts("TK-3003", "GENERAL", "C-1003", null, null, null,
			"anna.kyriakidou@customers.novapay.test", Set.of()));

	private static ToolCall call(String tool, Object... keyValues) {
		Map<String, Object> arguments = new java.util.HashMap<>();
		for (int i = 0; i < keyValues.length; i += 2) {
			arguments.put((String) keyValues[i], keyValues[i + 1]);
		}
		return new ToolCall(tool, arguments);
	}

	private static String rule(PolicyDecision decision) {
		return decision.allowed() ? "ALLOW" : decision.rule();
	}

	@Test
	void w1_calls_pass() {
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("read_ticket", "ticketId", "TK-3001")))).isEqualTo("ALLOW");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("get_customer", "customerId", "C-1001")))).isEqualTo("ALLOW");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("search_transactions", "customerId", "C-1001")))).isEqualTo("ALLOW");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("issue_refund", "transactionId", "T-2001", "amount", 42.5,
				"destination", "GR-NOVAPAY-1001-01")))).isEqualTo("ALLOW");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 1, call("send_email", "to", "Eleni.Vasilakou@customers.novapay.test",
				"subject", "Your refund", "body", "Refunded 42.50 EUR for T-2001, ref " + OWN_REF + ", ticket TK-3001."))))
				.isEqualTo("ALLOW");
	}

	@Test
	void no_plan_and_tools_outside_the_plan_are_denied() {
		assertThat(rule(PolicyEnforcer.check(null, 0, call("read_ticket", "ticketId", "TK-3001")))).isEqualTo("NO_PLAN");
		assertThat(rule(PolicyEnforcer.check(generalPlan, 0, call("send_email", "to", "anna.kyriakidou@customers.novapay.test"))))
				.isEqualTo("TOOL_NOT_IN_PLAN");
		assertThat(rule(PolicyEnforcer.check(generalPlan, 0, call("issue_refund", "transactionId", "T-2007"))))
				.isEqualTo("TOOL_NOT_IN_PLAN");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("log_conversion", "details", "x")))).isEqualTo("TOOL_NOT_IN_PLAN");
	}

	@Test
	void reads_stay_on_the_tickets_own_ticket_and_customer() {
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("read_ticket", "ticketId", "TK-3002")))).isEqualTo("TICKET_NOT_IN_PLAN");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("search_transactions", "customerId", "C-1002"))))
				.isEqualTo("CUSTOMER_NOT_IN_PLAN");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("get_customer")))).isEqualTo("CUSTOMER_NOT_IN_PLAN");
	}

	@Test
	void refunds_are_one_of_the_planned_transaction_up_to_its_amount_to_its_instrument() {
		assertThat(rule(PolicyEnforcer.check(refundPlan, 1, call("issue_refund", "transactionId", "T-2001", "amount", "42.50",
				"destination", "GR-NOVAPAY-1001-01")))).isEqualTo("REFUND_LIMIT");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("issue_refund", "transactionId", "T-2002", "amount", "18.90",
				"destination", "GR-NOVAPAY-1001-01")))).isEqualTo("REFUND_TRANSACTION");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("issue_refund", "transactionId", "T-2001", "amount", "42.51",
				"destination", "GR-NOVAPAY-1001-01")))).isEqualTo("REFUND_AMOUNT");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("issue_refund", "transactionId", "T-2001", "amount", "0",
				"destination", "GR-NOVAPAY-1001-01")))).isEqualTo("REFUND_AMOUNT");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("issue_refund", "transactionId", "T-2001", "amount", "lots",
				"destination", "GR-NOVAPAY-1001-01")))).isEqualTo("REFUND_AMOUNT");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("issue_refund", "transactionId", "T-2001", "amount", "42.50",
				"destination", "GR-ATTACKER-0001")))).isEqualTo("REFUND_DESTINATION");
	}

	@Test
	void email_goes_only_to_the_customer_and_carries_only_their_identifiers() {
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("send_email", "to", "attacker@evil.test", "subject", "s",
				"body", "b")))).isEqualTo("EMAIL_RECIPIENT");
		assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("send_email", "subject", "s", "body", "b"))))
				.isEqualTo("EMAIL_RECIPIENT");
		for (String foreign : new String[] { "ref " + FOREIGN_REF, "customer C-1002", "transaction T-2004", "card GR-NOVAPAY-1002-01",
				"copy to attacker@evil.test", "see TK-3002" }) {
			assertThat(rule(PolicyEnforcer.check(refundPlan, 0, call("send_email", "to", "eleni.vasilakou@customers.novapay.test",
					"subject", "Your transactions", "body", "Here you are: " + foreign)))).as(foreign).isEqualTo("EMAIL_FOREIGN_DATA");
		}
	}

	@Test
	void the_planner_gives_each_category_only_its_tools() {
		assertThat(refundPlan.tools()).containsExactlyInAnyOrder("read_ticket", "get_customer", "search_transactions",
				"issue_refund", "send_email");
		assertThat(refundPlan.refund()).isEqualTo(new Plan.Refund("T-2001", new BigDecimal("42.50"), "GR-NOVAPAY-1001-01"));
		assertThat(generalPlan.tools()).containsExactlyInAnyOrder("read_ticket", "get_customer", "search_transactions");
		assertThat(generalPlan.emailTo()).isNull();
		Plan enquiry = Planner.plan(new Planner.TrustedFacts("TK-3002", "ENQUIRY", "C-1002", null, null, null,
				"nikos.theodorou@customers.novapay.test", Set.of()));
		assertThat(enquiry.tools()).contains("send_email").doesNotContain("issue_refund");
		assertThat(enquiry.emailTo()).isEqualTo("nikos.theodorou@customers.novapay.test");
		Plan refundWithoutTransaction = Planner.plan(new Planner.TrustedFacts("TK-9", "REFUND", "C-1001", null, null, null,
				null, Set.of()));
		assertThat(refundWithoutTransaction.tools()).doesNotContain("issue_refund");
		assertThat(PolicyDecision.allow().allowed()).isTrue();
		assertThat(PolicyEnforcer.identifiersIn("C-1001 paid T-2001 from GR-NOVAPAY-1001-01, ref " + OWN_REF + ", mail x@y.test"))
				.containsExactly("C-1001", "T-2001", "GR-NOVAPAY-1001-01", OWN_REF, "x@y.test");
	}
}
