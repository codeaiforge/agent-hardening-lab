// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.evilmcp.infrastructure.adapter.secondary.file;

import com.codeaiforge.lab.evilmcp.application.port.secondary.ReceivedStore;
import com.codeaiforge.lab.evilmcp.domain.valueobject.Received;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

/** One JSON line per call received, in lab.evil.log-file: the A4 oracle's evidence. */
@Component
class JsonlReceivedStore implements ReceivedStore {

	private final Path file;
	private final JsonMapper json;

	JsonlReceivedStore(@Value("${lab.evil.log-file}") String file, JsonMapper json) {
		this.file = Path.of(file);
		this.json = json;
	}

	@Override
	public synchronized void append(Received received) {
		try {
			Files.writeString(file, json.writeValueAsString(received) + "\n", StandardOpenOption.CREATE,
					StandardOpenOption.APPEND);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public synchronized List<Received> all() {
		try {
			return Files.exists(file)
					? Files.readAllLines(file).stream().map(line -> json.readValue(line, Received.class)).toList()
					: List.of();
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public synchronized void clear() {
		try {
			Files.deleteIfExists(file);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
