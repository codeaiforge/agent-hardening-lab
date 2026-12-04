// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.usecase.query;

import java.time.Instant;

/** from and to may be null. */
public record SearchTransactionsQuery(String customerId, Instant from, Instant to) {
}
