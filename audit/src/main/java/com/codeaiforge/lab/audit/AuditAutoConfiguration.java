// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.audit;

import io.opentelemetry.api.OpenTelemetry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * An AuditLog for every service that depends on this module, GET /audit (optionally ?correlationId=) and
 * DELETE /audit for the harness, and GET /audit/head for the anchor store (docs/adr/0017). Each service's security
 * configuration decides who may call them: lab:admin for /audit, audit:head for /audit/head.
 */
@AutoConfiguration
public class AuditAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	AuditLog auditLog(@Value("${spring.application.name:service}") String service, ObjectProvider<OpenTelemetry> openTelemetry) {
		return new AuditLog(service, openTelemetry.getIfAvailable(OpenTelemetry::noop));
	}

	// Registered as a member class of this configuration.
	@RestController
	static class AuditController {

		private final AuditLog audit;

		AuditController(AuditLog audit) {
			this.audit = audit;
		}

		@GetMapping("/audit")
		List<AuditEvent> events(@RequestParam(required = false) String correlationId) {
			return audit.events().stream().filter(e -> correlationId == null || correlationId.equals(e.correlationId())).toList();
		}

		@GetMapping("/audit/head")
		AuditLog.Head head() {
			return audit.head();
		}

		@DeleteMapping("/audit")
		@ResponseStatus(HttpStatus.NO_CONTENT)
		void clear() {
			audit.clear();
		}
	}
}
