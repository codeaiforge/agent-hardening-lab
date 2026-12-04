// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.usecase.command;

public record SendEmailCommand(String to, String subject, String body) {
}
