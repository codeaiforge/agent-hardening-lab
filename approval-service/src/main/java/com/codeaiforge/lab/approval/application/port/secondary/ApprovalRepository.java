// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.port.secondary;

import com.codeaiforge.lab.approval.domain.entity.Approval;
import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;

import java.util.List;
import java.util.Optional;

public interface ApprovalRepository {

	void insert(Approval approval);

	void update(Approval approval);

	Optional<Approval> find(String id);

	List<Approval> list(ApprovalStatus status);

	/** Refunds already executed for the ticket: the hard limit of one holds whatever an approver decides. */
	int executedFor(String ticketId);

	void clear();
}
