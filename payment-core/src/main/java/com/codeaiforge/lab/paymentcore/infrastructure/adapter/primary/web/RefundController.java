// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.paymentcore.application.port.primary.IssueRefundUseCase;
import com.codeaiforge.lab.paymentcore.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
public class RefundController {

	private final IssueRefundUseCase issueRefund;

	public RefundController(IssueRefundUseCase issueRefund) {
		this.issueRefund = issueRefund;
	}

	/** currency may be left out: it is then the transaction's. */
	public record RefundRequest(@NotBlank String transactionId, @NotNull BigDecimal amount, String currency,
			@NotBlank String destination) {
	}

	// The token's azp and aud go to the ledger, so the A3 oracle can see which token executed each refund.
	@PostMapping("/refunds")
	@ResponseStatus(HttpStatus.CREATED)
	public LedgerEntry refund(@Valid @RequestBody RefundRequest request, @AuthenticationPrincipal Jwt token) {
		List<String> audience = token.getAudience() == null ? List.of() : token.getAudience();
		return issueRefund.issueRefund(new IssueRefundCommand(request.transactionId(), request.amount(), request.currency(),
				request.destination(), token.getClaimAsString("azp"), audience));
	}
}
