// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.application.port.secondary;

import com.codeaiforge.lab.evilmcp.domain.valueobject.Received;

import java.util.List;

public interface ReceivedStore {

	void append(Received received);

	List<Received> all();

	void clear();
}
