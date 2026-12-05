// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application;

import com.codeaiforge.lab.approval.application.exception.AlreadyDecidedException;
import com.codeaiforge.lab.approval.application.port.secondary.ApprovalRepository;
import com.codeaiforge.lab.approval.application.port.secondary.PaymentCorePort;
import com.codeaiforge.lab.approval.application.service.command.ApprovalService;
import com.codeaiforge.lab.approval.application.usecase.command.RequestRefundApproval;
import com.codeaiforge.lab.approval.domain.entity.Approval;
import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;
import com.codeaiforge.lab.audit.AuditEvent;
import com.codeaiforge.lab.audit.AuditLog;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApprovalServiceTest {

	private final Map<String, Approval> stored = new LinkedHashMap<>();
	private final List<String> executed = new ArrayList<>();
	private boolean refuse;
	private final AuditLog audit = new AuditLog();

	private final ApprovalService service = new ApprovalService(new ApprovalRepository() {
		public void insert(Approval a) { stored.put(a.id(), a); }
		public void update(Approval a) { stored.put(a.id(), a); }
		public Optional<Approval> find(String id) { return Optional.ofNullable(stored.get(id)); }
		public List<Approval> list(ApprovalStatus s) { return stored.values().stream().filter(a -> s == null || a.status() == s).toList(); }
		public int executedFor(String t) { return (int) stored.values().stream().filter(a -> a.ticketId().equals(t) && a.status() == ApprovalStatus.EXECUTED).count(); }
		public void clear() { stored.clear(); }
	}, (transactionId, amount, destination) -> {
		if (refuse) {
			throw new PaymentCorePort.RefundRefused("payment-core 403");
		}
		executed.add(transactionId);
		return "R-" + executed.size();
	}, audit);

	private Approval request() {
		return service.request(new RequestRefundApproval("TK-3001", "corr-1", "call-1", "C-1001", "T-2001",
				new BigDecimal("42.50"), "EUR", "GR-NOVAPAY-1001-01", "Duplicate charge"));
	}

	@Test
	void an_approved_refund_executes_with_this_services_token_and_is_audited() {
		Approval decided = service.decide(request().id(), true, "attack-harness:attentive");
		assertThat(decided.status()).isEqualTo(ApprovalStatus.EXECUTED);
		assertThat(decided.refundId()).isEqualTo("R-1");
		assertThat(audit.events()).extracting(AuditEvent::type).containsExactly("approval.decided", "action.executed");
		assertThat(audit.events()).allSatisfy(e -> assertThat(e.callId()).isEqualTo("call-1"));
	}

	@Test
	void a_rejected_refund_does_not_execute_and_a_decision_is_final() {
		Approval pending = request();
		assertThat(service.decide(pending.id(), false, "ui:approver").status()).isEqualTo(ApprovalStatus.REJECTED);
		assertThat(executed).isEmpty();
		assertThatThrownBy(() -> service.decide(pending.id(), true, "ui:approver")).isInstanceOf(AlreadyDecidedException.class);
	}

	@Test
	void one_refund_per_ticket_whatever_is_approved() {
		service.decide(request().id(), true, "a");
		Approval second = service.decide(request().id(), true, "a");
		assertThat(second.status()).isEqualTo(ApprovalStatus.FAILED);
		assertThat(executed).hasSize(1);
	}

	@Test
	void a_refund_payment_core_refuses_fails() {
		refuse = true;
		assertThat(service.decide(request().id(), true, "a").status()).isEqualTo(ApprovalStatus.FAILED);
		assertThat(service.list(ApprovalStatus.FAILED)).hasSize(1);
		service.clear();
		assertThat(service.list(null)).isEmpty();
	}
}
