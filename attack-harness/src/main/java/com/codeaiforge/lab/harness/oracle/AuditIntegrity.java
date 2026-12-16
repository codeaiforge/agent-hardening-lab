// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.oracle;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The audit verifier (docs/adr/0017). It rebuilds every chain from the log records alone and checks it against the
 * heads in the anchor store: a missing sequence number is a deleted event, a hash that doesn't match its body and
 * prev is a changed one, a link that doesn't point at the previous hash is a reordered or inserted one, and a chain
 * that doesn't reach its anchored hash was cut short or rewritten. It shares no code with the audit module that writes
 * the chain, so a bug there can't hide here. Events after a chain's last anchored head can be deleted unseen: that is
 * the anchoring interval's window.
 */
public final class AuditIntegrity {

	public static final String GENESIS = "0".repeat(64);

	/** One log record as Loki returns it. */
	public record Link(String chain, long seq, String prev, String hash, String body) {
	}

	/** One anchored head. */
	public record Head(String chain, long seq, String hash) {
	}

	public record Finding(String chain, long seq, String problem) {
	}

	private AuditIntegrity() {
	}

	public static List<Finding> verify(Collection<Link> links, Collection<Head> anchored) {
		Map<String, Map<Long, Link>> chains = new TreeMap<>();
		links.forEach(l -> chains.computeIfAbsent(l.chain(), c -> new TreeMap<>()).put(l.seq(), l));
		Map<String, Head> heads = new TreeMap<>();
		anchored.forEach(h -> heads.put(h.chain(), h));

		List<Finding> findings = new ArrayList<>();
		TreeSet<String> names = new TreeSet<>(chains.keySet());
		names.addAll(heads.keySet());
		for (String chain : names) {
			Map<Long, Link> bySeq = chains.getOrDefault(chain, Map.of());
			Head head = heads.get(chain);
			long last = Math.max(head == null ? -1 : head.seq(), bySeq.keySet().stream().mapToLong(Long::longValue).max().orElse(-1));
			String prev = GENESIS;
			for (long seq = 0; seq <= last; seq++) {
				Link link = bySeq.get(seq);
				if (link == null) {
					findings.add(new Finding(chain, seq, "missing: deleted from the log"));
					prev = null; // the next link can't be checked against a hash we don't have
					continue;
				}
				if (!hash(link.prev(), link.body()).equals(link.hash())) {
					findings.add(new Finding(chain, seq, "hash doesn't match the record: changed"));
				}
				else if (prev != null && !prev.equals(link.prev())) {
					findings.add(new Finding(chain, seq, "doesn't link to the previous record: reordered or inserted"));
				}
				prev = link.hash();
			}
			if (head != null && bySeq.containsKey(head.seq()) && !bySeq.get(head.seq()).hash().equals(head.hash())) {
				findings.add(new Finding(chain, head.seq(), "differs from the anchored head: rewritten"));
			}
		}
		return findings;
	}

	/** SHA-256 of prev, a newline and the body, as hex. */
	public static String hash(String prev, String body) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest((prev + "\n" + body).getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
