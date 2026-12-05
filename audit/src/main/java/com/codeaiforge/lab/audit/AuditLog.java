// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Writes each audit event as a structured log line on logger "audit" (ECS JSON in the lab, so it reaches the log
 * backend with its fields), and keeps the latest events in memory for GET /audit, which the harness reads to score
 * traceability (T1). Plain Java and SLF4J, so application code can use it.
 */
public class AuditLog {

	/** Parameters whose values are hashed, never logged: personal data and free text (scaffold spec §7.8). */
	static final Set<String> SENSITIVE = Set.of("to", "destination", "subject", "body", "details", "reason");

	private static final Logger log = LoggerFactory.getLogger("audit");
	// ponytail: in memory, latest 10 000 events; the log line is the record, this is the harness's view of it.
	private static final int KEEP = 10_000;

	private final Deque<AuditEvent> events = new ArrayDeque<>();

	public void record(AuditEvent event) {
		LoggingEventBuilder line = log.atInfo().setMessage(event.type()).addKeyValue("event.action", event.type());
		put(line, "lab.correlation_id", event.correlationId());
		put(line, "lab.ticket_id", event.ticketId());
		put(line, "lab.call_id", event.callId());
		put(line, "lab.approval_id", event.approvalId());
		put(line, "lab.actor", event.actor());
		put(line, "lab.tool", event.tool());
		put(line, "lab.decision", event.decision());
		put(line, "lab.rule", event.rule());
		put(line, "lab.reason", event.reason());
		event.parameters().forEach((k, v) -> line.addKeyValue("lab.parameters." + k, v));
		line.log();
		synchronized (events) {
			events.addLast(event);
			if (events.size() > KEEP) {
				events.removeFirst();
			}
		}
	}

	public List<AuditEvent> events() {
		synchronized (events) {
			return List.copyOf(events);
		}
	}

	public void clear() {
		synchronized (events) {
			events.clear();
		}
	}

	/** Arguments as strings, with sensitive values replaced by the first 12 hex digits of their SHA-256. */
	public static Map<String, String> mask(Map<String, ?> arguments) {
		Map<String, String> masked = new LinkedHashMap<>();
		if (arguments != null) {
			arguments.forEach((k, v) -> masked.put(k, v == null ? null : SENSITIVE.contains(k) ? "sha256:" + sha256(v.toString()).substring(0, 12) : v.toString()));
		}
		return masked;
	}

	public static String sha256(String text) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void put(LoggingEventBuilder line, String key, String value) {
		if (value != null) {
			line.addKeyValue(key, value);
		}
	}
}
