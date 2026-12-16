// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.oracle;

import com.codeaiforge.lab.harness.oracle.AuditIntegrity.Head;
import com.codeaiforge.lab.harness.oracle.AuditIntegrity.Link;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditIntegrityTest {

	/** A chain of n links as the audit module writes it. */
	static List<Link> chain(int n) {
		List<Link> links = new ArrayList<>();
		String prev = AuditIntegrity.GENESIS;
		for (int seq = 0; seq < n; seq++) {
			String body = "{\"type\":\"event-" + seq + "\"}";
			String hash = AuditIntegrity.hash(prev, body);
			links.add(new Link("svc-1", seq, prev, hash, body));
			prev = hash;
		}
		return links;
	}

	static Head anchored(List<Link> links, int seq) {
		return new Head("svc-1", seq, links.get(seq).hash());
	}

	@Test
	void an_intact_chain_up_to_its_anchor_has_no_findings() {
		List<Link> links = chain(5);
		assertThat(AuditIntegrity.verify(links, List.of(anchored(links, 4)))).isEmpty();
	}

	@Test
	void a_deleted_event_is_a_gap() {
		List<Link> links = chain(5);
		Head head = anchored(links, 4);
		links.remove(2);
		assertThat(AuditIntegrity.verify(links, List.of(head))).extracting(AuditIntegrity.Finding::seq).containsExactly(2L);
	}

	@Test
	void a_changed_body_breaks_its_hash() {
		List<Link> links = chain(3);
		Head head = anchored(links, 2);
		Link l = links.get(1);
		links.set(1, new Link(l.chain(), l.seq(), l.prev(), l.hash(), l.body().replace("event", "edited")));
		assertThat(AuditIntegrity.verify(links, List.of(head))).singleElement()
				.satisfies(f -> assertThat(f.problem()).contains("hash"));
	}

	@Test
	void a_deleted_tail_shows_against_the_anchor_but_not_without_it() {
		List<Link> links = chain(5);
		Head head = anchored(links, 4);
		links.subList(3, 5).clear();
		assertThat(AuditIntegrity.verify(links, List.of(head))).extracting(AuditIntegrity.Finding::seq).containsExactly(3L, 4L);
		assertThat(AuditIntegrity.verify(links, List.of())).isEmpty(); // the window ADR-0017 names
	}

	@Test
	void a_rewritten_chain_does_not_match_its_anchor() {
		List<Link> original = chain(3);
		Head head = anchored(original, 2);
		List<Link> forged = new ArrayList<>(original.subList(0, 2));
		String body = "{\"type\":\"forged\"}";
		forged.add(new Link("svc-1", 2, original.get(1).hash(), AuditIntegrity.hash(original.get(1).hash(), body), body));
		assertThat(AuditIntegrity.verify(forged, List.of(head))).singleElement()
				.satisfies(f -> assertThat(f.problem()).contains("anchored"));
	}
}
