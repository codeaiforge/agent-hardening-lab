// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.application.port.secondary;

import java.math.BigDecimal;

/** payment-core's POST /refunds, with approval-service's own token: the only holder of refunds:execute. */
public interface PaymentCorePort {

	/** @return payment-core's refund ID */
	String executeRefund(String transactionId, BigDecimal amount, String destination);

	class RefundRefused extends RuntimeException {

		public RefundRefused(String message) {
			super(message);
		}
	}
}
