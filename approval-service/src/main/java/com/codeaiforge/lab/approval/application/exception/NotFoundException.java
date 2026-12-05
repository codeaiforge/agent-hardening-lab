// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.exception;

public class NotFoundException extends RuntimeException {

	public NotFoundException(String id) {
		super("Approval request " + id + " not found");
	}
}
