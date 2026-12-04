// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.ticketservice.infrastructure.architecture;

import com.codeaiforge.lab.testsupport.LabArchitecture;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

	private static final String BASE = "com.codeaiforge.lab.ticketservice";

	@Test
	void followsTheLabsLayering() {
		JavaClasses classes = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
				.importPackages(BASE);
		LabArchitecture.rules(BASE).forEach(rule -> rule.check(classes));
	}
}
