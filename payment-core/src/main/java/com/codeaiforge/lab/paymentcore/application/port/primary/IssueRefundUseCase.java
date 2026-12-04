// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.port.primary;

import com.codeaiforge.lab.paymentcore.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;

/** Executes a refund (scope refunds:execute in hardened, held only by approval-service). */
public interface IssueRefundUseCase {

	LedgerEntry issueRefund(IssueRefundCommand command);
}
