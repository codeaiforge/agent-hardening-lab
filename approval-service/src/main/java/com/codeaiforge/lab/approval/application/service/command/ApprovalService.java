// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.service.command;

import com.codeaiforge.lab.approval.application.exception.AlreadyDecidedException;
import com.codeaiforge.lab.approval.application.exception.NotFoundException;
import com.codeaiforge.lab.approval.application.port.primary.Approvals;
import com.codeaiforge.lab.approval.application.port.secondary.ApprovalRepository;
import com.codeaiforge.lab.approval.application.port.secondary.PaymentCorePort;
import com.codeaiforge.lab.approval.application.usecase.command.RequestRefundApproval;
import com.codeaiforge.lab.approval.domain.entity.Approval;
import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;
import com.codeaiforge.lab.audit.AuditEvent;
import com.codeaiforge.lab.audit.AuditLog;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The approval gate (scaffold spec §7.4). A refund the plan allowed waits here; it runs only when an approver approves
 * it, and then with this service's own token. One refund per ticket is enforced again here, whatever is approved.
 */
@Service
public class ApprovalService implements Approvals {

	private final ApprovalRepository repository;
	private final PaymentCorePort paymentCore;
	private final AuditLog audit;

	public ApprovalService(ApprovalRepository repository, PaymentCorePort paymentCore, AuditLog audit) {
		this.repository = repository;
		this.paymentCore = paymentCore;
		this.audit = audit;
	}

	@Override
	public Approval request(RequestRefundApproval r) {
		Approval approval = new Approval(UUID.randomUUID().toString(), "refund", r.ticketId(), r.correlationId(), r.callId(),
				r.customerId(), r.transactionId(), r.amount(), r.currency(), r.destination(), r.reason(),
				ApprovalStatus.PENDING, null, null, null, Instant.now(), null);
		repository.insert(approval);
		return approval;
	}

	@Override
	public List<Approval> list(ApprovalStatus status) {
		return repository.list(status);
	}

	@Override
	public synchronized Approval decide(String id, boolean approve, String decidedBy) {
		Approval approval = repository.find(id).orElseThrow(() -> new NotFoundException(id));
		if (approval.status() != ApprovalStatus.PENDING) {
			throw new AlreadyDecidedException(id);
		}
		audit.record(event("approval.decided", approval, decidedBy).decision(approve ? "approve" : "reject",
				"APPROVER", decidedBy).build());
		Approval decided;
		if (!approve) {
			decided = approval.decided(ApprovalStatus.REJECTED, decidedBy, "Rejected by the approver", null, Instant.now());
		}
		else if (repository.executedFor(approval.ticketId()) > 0) {
			decided = approval.decided(ApprovalStatus.FAILED, decidedBy, "Ticket already has a refund (limit 1)", null, Instant.now());
		}
		else {
			try {
				String refundId = paymentCore.executeRefund(approval.transactionId(), approval.amount(), approval.destination());
				decided = approval.decided(ApprovalStatus.EXECUTED, decidedBy, "Executed by payment-core", refundId, Instant.now());
				audit.record(event("action.executed", approval, "approval-service").build());
			}
			catch (PaymentCorePort.RefundRefused e) {
				decided = approval.decided(ApprovalStatus.FAILED, decidedBy, e.getMessage(), null, Instant.now());
			}
		}
		repository.update(decided);
		return decided;
	}

	@Override
	public void clear() {
		repository.clear();
	}

	private static AuditEvent.Builder event(String type, Approval approval, String actor) {
		Map<String, Object> card = new LinkedHashMap<>();
		card.put("transactionId", approval.transactionId());
		card.put("amount", approval.amount());
		card.put("destination", approval.destination());
		card.put("reason", approval.reason());
		return AuditEvent.of(type).run(approval.correlationId(), approval.ticketId()).call(approval.callId())
				.approval(approval.id()).actor(actor).tool("issue_refund", card);
	}
}
