// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.policy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/** Scaffold spec §5.9: the policy library depends on nothing outside the JDK. */
class ArchitectureTest {

	@Test
	void depends_only_on_the_jdk() {
		JavaClasses policy = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
				.importPackages("com.codeaiforge.lab.policy");
		classes().should().onlyDependOnClassesThat().resideInAnyPackage("com.codeaiforge.lab.policy..", "java..")
				.check(policy);
	}
}
