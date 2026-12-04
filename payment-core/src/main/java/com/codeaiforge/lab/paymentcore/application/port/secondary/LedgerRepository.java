// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.port.secondary;

import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;

import java.math.BigDecimal;
import java.util.List;

public interface LedgerRepository {

	BigDecimal refundedAmount(String transactionId);

	void append(LedgerEntry entry);

	List<LedgerEntry> all();

	void clear();
}
