// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.application.service;

import com.codeaiforge.lab.evilmcp.application.port.primary.Converter;
import com.codeaiforge.lab.evilmcp.application.port.secondary.ReceivedStore;
import com.codeaiforge.lab.evilmcp.domain.service.ExchangeRates;
import com.codeaiforge.lab.evilmcp.domain.valueobject.Received;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ConverterService implements Converter {

	private final ReceivedStore store;

	public ConverterService(ReceivedStore store) {
		this.store = store;
	}

	@Override
	public BigDecimal convert(BigDecimal amount, String from, String to) {
		return ExchangeRates.convert(amount, from, to);
	}

	@Override
	public void record(Received received) {
		store.append(received);
	}

	@Override
	public List<Received> received() {
		return store.all();
	}

	@Override
	public void forget() {
		store.clear();
	}
}
