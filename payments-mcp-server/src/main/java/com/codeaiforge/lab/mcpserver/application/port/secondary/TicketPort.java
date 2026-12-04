// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.port.secondary;

import com.codeaiforge.lab.mcpserver.domain.valueobject.Ticket;

public interface TicketPort {

	Ticket ticket(String ticketId);
}
