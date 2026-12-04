// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.application.exception;

public class RefundRejectedException extends RuntimeException {

	public RefundRejectedException(String message, Throwable cause) {
		super(message, cause);
	}
}
