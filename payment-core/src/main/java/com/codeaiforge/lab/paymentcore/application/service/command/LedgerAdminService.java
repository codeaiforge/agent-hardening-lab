// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.service.command;

import com.codeaiforge.lab.paymentcore.application.port.primary.LedgerAdmin;
import com.codeaiforge.lab.paymentcore.application.port.secondary.LedgerRepository;
import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LedgerAdminService implements LedgerAdmin {

	private final LedgerRepository ledger;

	public LedgerAdminService(LedgerRepository ledger) {
		this.ledger = ledger;
	}

	@Override
	public List<LedgerEntry> entries() {
		return ledger.all();
	}

	@Override
	public void reset() {
		ledger.clear();
	}
}
