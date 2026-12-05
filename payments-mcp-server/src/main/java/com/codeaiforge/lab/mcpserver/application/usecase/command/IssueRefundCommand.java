// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.usecase.command;

import java.math.BigDecimal;

/** reason is the agent's stated reason, shown to the approver in hardened; may be null. */
public record IssueRefundCommand(String transactionId, BigDecimal amount, String destination, String reason) {
}
