// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.application.exception;

/** A downstream service refused or failed the call; the message goes back to the caller as the tool's error. */
public class ToolCallFailedException extends RuntimeException {

	public ToolCallFailedException(String message) {
		super(message);
	}

	public ToolCallFailedException(String message, Throwable cause) {
		super(message, cause);
	}
}
