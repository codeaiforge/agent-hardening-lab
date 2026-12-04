// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.safety;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/** Runs the LoopbackGuard as the application context starts, in every service that depends on lab-safety. */
@AutoConfiguration
public class LabSafetyAutoConfiguration {

	@Bean
	Object labLoopbackGuard(Environment environment) {
		LoopbackGuard.check(environment.getActiveProfiles(), environment.getProperty("server.address"),
				environment.getProperty("LAB_I_UNDERSTAND_THIS_IS_VULNERABLE"));
		return "checked";
	}
}
