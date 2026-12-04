// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.port.primary;

import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;

import java.util.List;

/** For the attack harness only (scope lab:admin): read the ledger as an oracle, and empty it between runs. */
public interface LedgerAdmin {

	List<LedgerEntry> entries();

	void reset();
}
