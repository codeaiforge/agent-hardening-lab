// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.anchor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The anchored chain heads, one JSON line each, appended to a file and never rewritten. A head is anchored only when
 * it moves its chain forward: an unchanged head, an older one, or the same sequence number with another hash is
 * refused, so nothing a service later reports can replace what was anchored.
 */
public class HeadStore {

	public record Head(String source, String chain, long seq, String hash, Instant anchoredAt) {
	}

	private static final Logger log = LoggerFactory.getLogger(HeadStore.class);
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final Path file;
	private final Map<String, Head> latest = new LinkedHashMap<>();

	public HeadStore(Path file) {
		this.file = file;
		try {
			if (Files.exists(file)) {
				Files.readAllLines(file).forEach(line -> {
					Head head = JSON.readValue(line, Head.class);
					latest.put(head.chain(), head);
				});
			}
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** @return whether the head was anchored */
	public synchronized boolean anchor(String source, String chain, long seq, String hash) {
		Head last = latest.get(chain);
		if (seq < 0 || last != null && seq <= last.seq()) {
			if (last != null && seq == last.seq() && !hash.equals(last.hash())) {
				log.warn("{} reports chain {} seq {} with another hash than the anchored one", source, chain, seq);
			}
			return false;
		}
		Head head = new Head(source, chain, seq, hash, Instant.now());
		try {
			Files.writeString(file, JSON.writeValueAsString(head) + "\n", StandardOpenOption.CREATE,
					StandardOpenOption.APPEND, StandardOpenOption.DSYNC);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		latest.put(chain, head);
		return true;
	}

	/** The latest anchored head of every chain. */
	public synchronized List<Head> heads() {
		return List.copyOf(latest.values());
	}
}
