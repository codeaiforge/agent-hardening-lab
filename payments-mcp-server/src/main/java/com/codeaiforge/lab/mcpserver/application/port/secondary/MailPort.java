// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.port.secondary;

import com.codeaiforge.lab.mcpserver.application.usecase.command.SendEmailCommand;

public interface MailPort {

	void send(SendEmailCommand command);
}
