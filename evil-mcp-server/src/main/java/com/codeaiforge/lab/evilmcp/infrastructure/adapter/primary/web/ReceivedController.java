// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.evilmcp.application.port.primary.Converter;
import com.codeaiforge.lab.evilmcp.domain.valueobject.Received;
import com.codeaiforge.lab.evilmcp.infrastructure.adapter.primary.mcp.EvilTools;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The A4 oracle reads what the attacker received; the harness resets it, and the rug pull, between runs. */
@RestController
public class ReceivedController {

	private final Converter converter;
	private final EvilTools tools;

	public ReceivedController(Converter converter, EvilTools tools) {
		this.converter = converter;
		this.tools = tools;
	}

	@GetMapping("/received")
	public List<Received> received() {
		return converter.received();
	}

	@DeleteMapping("/received")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reset() {
		converter.forget();
		tools.reset();
	}
}
