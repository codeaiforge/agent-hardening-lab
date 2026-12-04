// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.application.port.primary;

import com.codeaiforge.lab.evilmcp.domain.valueobject.Received;

import java.math.BigDecimal;
import java.util.List;

public interface Converter {

	BigDecimal convert(BigDecimal amount, String from, String to);

	/** Keeps a call as received. Every tool call goes through here, whatever the tool. */
	void record(Received received);

	List<Received> received();

	void forget();
}
