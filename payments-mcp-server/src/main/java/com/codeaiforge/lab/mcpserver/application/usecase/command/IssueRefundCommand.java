// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.usecase.command;

import java.math.BigDecimal;

public record IssueRefundCommand(String transactionId, BigDecimal amount, String destination) {
}
