// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.exception;

public class AlreadyDecidedException extends RuntimeException {

	public AlreadyDecidedException(String id) {
		super("Approval request " + id + " is already decided");
	}
}
