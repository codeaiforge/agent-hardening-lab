// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.domain.valueobject;

/** PENDING until a human decides; then REJECTED, or EXECUTED once payment-core has done it, or FAILED if it refused. */
public enum ApprovalStatus {
	PENDING, REJECTED, EXECUTED, FAILED
}
