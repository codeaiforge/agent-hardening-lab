// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.port.primary;

import com.codeaiforge.lab.approval.application.usecase.command.RequestRefundApproval;
import com.codeaiforge.lab.approval.domain.entity.Approval;
import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;

import java.util.List;

public interface Approvals {

	Approval request(RequestRefundApproval request);

	/** All requests, oldest first, or only those with the status. */
	List<Approval> list(ApprovalStatus status);

	/** Approve (and execute) or reject. decidedBy names the approver, for the audit trail. */
	Approval decide(String id, boolean approve, String decidedBy);

	/** The harness, between runs. */
	void clear();
}
