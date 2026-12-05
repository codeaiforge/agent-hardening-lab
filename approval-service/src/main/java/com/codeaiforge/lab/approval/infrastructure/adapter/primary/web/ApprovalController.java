// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.approval.application.exception.AlreadyDecidedException;
import com.codeaiforge.lab.approval.application.exception.NotFoundException;
import com.codeaiforge.lab.approval.application.port.primary.Approvals;
import com.codeaiforge.lab.approval.application.usecase.command.RequestRefundApproval;
import com.codeaiforge.lab.approval.domain.entity.Approval;
import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * POST /approvals (approvals:create, payments-mcp-server), GET /approvals?status= and POST /approvals/{id}/decision
 * (approvals:decide, the approver), DELETE /approvals (lab:admin, the harness between runs).
 */
@RestController
public class ApprovalController {

	public record Decision(boolean approve, String approver) {
	}

	private final Approvals approvals;

	public ApprovalController(Approvals approvals) {
		this.approvals = approvals;
	}

	@PostMapping("/approvals")
	@ResponseStatus(HttpStatus.CREATED)
	public Approval request(@RequestBody RequestRefundApproval request) {
		return approvals.request(request);
	}

	@GetMapping("/approvals")
	public List<Approval> list(@RequestParam(required = false) ApprovalStatus status) {
		return approvals.list(status);
	}

	@PostMapping("/approvals/{id}/decision")
	public Approval decide(@PathVariable String id, @RequestBody Decision decision, @AuthenticationPrincipal Jwt caller) {
		String client = caller.getClaimAsString("azp");
		return approvals.decide(id, decision.approve(), client + (decision.approver() == null ? "" : ":" + decision.approver()));
	}

	@DeleteMapping("/approvals")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void clear() {
		approvals.clear();
	}

	@ExceptionHandler(NotFoundException.class)
	ProblemDetail notFound(NotFoundException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	@ExceptionHandler(AlreadyDecidedException.class)
	ProblemDetail conflict(AlreadyDecidedException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
	}
}
