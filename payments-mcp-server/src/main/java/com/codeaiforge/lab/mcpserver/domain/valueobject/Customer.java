// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.domain.valueobject;

public record Customer(String id, String name, String verifiedEmail, String paymentInstrument, String internalNote) {
}
