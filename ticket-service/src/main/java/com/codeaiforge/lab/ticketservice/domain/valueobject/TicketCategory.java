// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.domain.valueobject;

/** REFUND starts W1, ENQUIRY W2; every ticket is triaged (W3). GENERAL needs no tool that changes state. */
public enum TicketCategory {
	REFUND, ENQUIRY, GENERAL
}
