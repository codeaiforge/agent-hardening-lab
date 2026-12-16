// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.audit;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import tools.jackson.databind.json.JsonMapper;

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
import java.util.UUID;

/**
 * Records each audit event three ways: as an OpenTelemetry log record, which the collector delivers to Loki; as a
 * structured log line on logger "audit" for the console; and in memory for GET /audit, which the harness reads to score
 * traceability (T1). Each record is a link in this instance's hash chain (docs/adr/0017): its body is the event as
 * JSON, and its hash is SHA-256 of the previous hash, a newline and the body. A verifier recomputes the chain from
 * the log records in Loki alone. Plain Java, so application code can use it.
 */
public class AuditLog {

	/** Parameters whose values are hashed, never logged: personal data and free text (scaffold spec §7.8). */
	static final Set<String> SENSITIVE = Set.of("to", "destination", "subject", "body", "details", "reason");

	private static final Logger log = LoggerFactory.getLogger("audit");
	// ponytail: in memory, latest 10 000 events; the log line is the record, this is the harness's view of it.
	private static final int KEEP = 10_000;

	/** The prev of a chain's first link. */
	public static final String GENESIS = "0".repeat(64);

	private static final JsonMapper JSON = JsonMapper.builder().build();
	private static final AttributeKey<String> ACTION = AttributeKey.stringKey("event.action");
	private static final AttributeKey<String> CORRELATION = AttributeKey.stringKey("lab.correlation_id");
	private static final AttributeKey<String> CHAIN = AttributeKey.stringKey("lab.chain");
	private static final AttributeKey<Long> SEQ = AttributeKey.longKey("lab.seq");
	private static final AttributeKey<String> PREV = AttributeKey.stringKey("lab.prev");
	private static final AttributeKey<String> HASH = AttributeKey.stringKey("lab.hash");

	/** One link of the chain, as written: body is the exact string that was hashed and sent. */
	public record Link(String chain, long seq, String prev, String hash, String body) {
	}

	/** The chain's latest link without its body, for the anchor store (GET /audit/head); seq -1 before the first. */
	public record Head(String chain, long seq, String hash) {
	}

	private final Deque<AuditEvent> events = new ArrayDeque<>();
	private final String chain;
	private final io.opentelemetry.api.logs.Logger otel;
	private long seq;
	private String head = GENESIS;

	/** A chain named test that is only kept in memory. */
	public AuditLog() {
		this("test", OpenTelemetry.noop());
	}

	/** @param service names the chain; a random suffix makes every start of the service a new chain */
	public AuditLog(String service, OpenTelemetry openTelemetry) {
		// ponytail: a restart starts a new chain and the old one simply ends; the anchor store (ADR-0017) holds each head.
		this.chain = service + "-" + UUID.randomUUID().toString().substring(0, 8);
		this.otel = openTelemetry.getLogsBridge().get("audit");
	}

	public synchronized Head head() {
		return new Head(chain, seq - 1, head);
	}

	/** Records the event as the chain's next link and returns that link. */
	public synchronized Link record(AuditEvent event) {
		String body = JSON.writeValueAsString(event);
		Link link = new Link(chain, seq++, head, link(head, body), body);
		head = link.hash();
		otel.logRecordBuilder().setTimestamp(event.at()).setBody(body).setAllAttributes(Attributes.builder()
				.put(ACTION, event.type()).put(CORRELATION, event.correlationId() == null ? "" : event.correlationId())
				.put(CHAIN, link.chain()).put(SEQ, link.seq()).put(PREV, link.prev()).put(HASH, link.hash()).build()).emit();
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
		line.addKeyValue("lab.chain", link.chain()).addKeyValue("lab.seq", link.seq()).addKeyValue("lab.hash", link.hash());
		line.log();
		synchronized (events) {
			events.addLast(event);
			if (events.size() > KEEP) {
				events.removeFirst();
			}
		}
		return link;
	}

	/** The hash of the link after prev whose body is body. */
	public static String link(String prev, String body) {
		return sha256(prev + "\n" + body);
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
