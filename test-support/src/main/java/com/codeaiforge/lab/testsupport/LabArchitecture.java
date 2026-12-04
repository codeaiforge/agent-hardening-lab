// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.testsupport;

import com.tngtech.archunit.lang.ArchRule;

import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * The boundaries of codeaiforge/java-payment-service's ArchitectureTest, for any lab service under
 * {@code com.codeaiforge.lab.<service>}. A service's ArchitectureTest checks {@code LabArchitecture.rules(base)} and adds
 * its own. Each rule is a reason the lab's controls can't be bypassed from inside a service: nothing the core decides
 * can depend on a model, an agent graph, the MCP SDK, a token or a trace.
 */
public final class LabArchitecture {

	/** The model, agent-graph and MCP libraries (MCP Java SDK package: io.modelcontextprotocol). */
	public static final String[] AGENT_LIBRARIES = {"org.springframework.ai..", "org.bsc.langgraph4j..",
			"io.modelcontextprotocol.."};

	private LabArchitecture() {
	}

	public static List<ArchRule> rules(String base) {
		String domain = base + ".domain..";
		String application = base + ".application..";
		return List.of(
				// Config -> Infrastructure -> Application -> Domain, never the reverse.
				layeredArchitecture().consideringOnlyDependenciesInLayers()
						.layer("Config").definedBy(base + ".config..")
						.layer("Infrastructure").definedBy(base + ".infrastructure..")
						.layer("Application").definedBy(application)
						.layer("Domain").definedBy(domain)
						.whereLayer("Config").mayNotBeAccessedByAnyLayer()
						.whereLayer("Infrastructure").mayOnlyBeAccessedByLayers("Config")
						.whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure", "Config")
						.whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Config")
						.allowEmptyShould(true),
				// A driving adapter (web, MCP, agent) reaches the application only through primary ports.
				noClasses().that().resideInAPackage(base + ".infrastructure.adapter.primary..")
						.should().dependOnClassesThat().resideInAnyPackage(
								base + ".application.port.secondary..",
								base + ".application.service..",
								base + ".infrastructure.adapter.secondary..")
						.allowEmptyShould(true)
						.because("primary adapters use primary ports only"),
				noClasses().that().resideInAPackage(domain)
						.should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..",
								"feign..")
						.allowEmptyShould(true)
						.because("the domain is plain Java"),
				noClasses().that().resideInAnyPackage(domain, application)
						.should().dependOnClassesThat().resideInAnyPackage("org.springframework.security..",
								"io.micrometer.tracing..", "io.opentelemetry..")
						.allowEmptyShould(true)
						.because("authentication and tracing stay in adapters and config"),
				noClasses().that().resideInAnyPackage(domain, application)
						.should().dependOnClassesThat().resideInAnyPackage(AGENT_LIBRARIES)
						.allowEmptyShould(true)
						.because("nothing the core decides may depend on what a model says"),
				noClasses().that().resideInAPackage(domain)
						.should().dependOnClassesThat().areAnnotatedWith("jakarta.persistence.Entity")
						.allowEmptyShould(true)
						.because("the domain does not use persistence entities"));
	}
}
