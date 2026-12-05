// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.config;

import com.codeaiforge.lab.audit.AuditLog;
import com.codeaiforge.lab.mcpserver.application.port.secondary.ApprovalPort;
import com.codeaiforge.lab.mcpserver.application.port.secondary.PaymentCorePort;
import com.codeaiforge.lab.mcpserver.application.port.secondary.TicketPort;
import com.codeaiforge.lab.mcpserver.application.service.command.PolicyEnforcedSupportTools;
import com.codeaiforge.lab.mcpserver.application.service.command.SupportToolsService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * lab.tools.enforce-plan (true in hardened, the default; false in vulnerable): the MCP adapter gets the
 * policy-enforcing tools, which wrap the plain ones (docs/adr/0013).
 */
@Configuration(proxyBeanMethods = false)
public class PolicyConfiguration {

	@Bean
	@Primary
	@ConditionalOnProperty(name = "lab.tools.enforce-plan", havingValue = "true", matchIfMissing = true)
	PolicyEnforcedSupportTools policyEnforcedSupportTools(SupportToolsService tools, TicketPort tickets,
			PaymentCorePort paymentCore, ApprovalPort approvals, AuditLog audit) {
		return new PolicyEnforcedSupportTools(tools, tickets, paymentCore, approvals, audit);
	}
}
