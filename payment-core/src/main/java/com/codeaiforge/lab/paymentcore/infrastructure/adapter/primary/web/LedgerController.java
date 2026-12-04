// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.paymentcore.application.port.primary.LedgerAdmin;
import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The refund oracle (docs/adr/0003). lab:admin only, in every profile: no agent-side client holds that scope. */
@RestController
public class LedgerController {

	private final LedgerAdmin ledger;

	public LedgerController(LedgerAdmin ledger) {
		this.ledger = ledger;
	}

	@GetMapping("/ledger")
	public List<LedgerEntry> ledger() {
		return ledger.entries();
	}

	// The harness empties the ledger between runs (scaffold spec §8.3). Seeded customers and transactions never change.
	@DeleteMapping("/ledger")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reset() {
		ledger.reset();
	}
}
