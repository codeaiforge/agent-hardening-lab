// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.anchor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class HeadStoreTest {

	@Test
	void anchors_only_heads_that_move_forward_and_appends_them(@TempDir Path dir) throws Exception {
		Path file = dir.resolve("heads.jsonl");
		HeadStore store = new HeadStore(file);

		assertThat(store.anchor("svc", "svc-1", -1, "0".repeat(64))).isFalse(); // no event yet
		assertThat(store.anchor("svc", "svc-1", 0, "a")).isTrue();
		assertThat(store.anchor("svc", "svc-1", 0, "a")).isFalse(); // unchanged
		assertThat(store.anchor("svc", "svc-1", 0, "b")).isFalse(); // same seq, other hash: never overwritten
		assertThat(store.anchor("svc", "svc-1", 3, "d")).isTrue();
		assertThat(store.anchor("svc", "svc-1", 2, "c")).isFalse(); // backwards

		assertThat(store.heads()).singleElement().satisfies(h -> {
			assertThat(h.seq()).isEqualTo(3);
			assertThat(h.hash()).isEqualTo("d");
		});
		assertThat(Files.readAllLines(file)).hasSize(2);
		// A restart reads the file back.
		assertThat(new HeadStore(file).heads()).containsExactlyElementsOf(store.heads());
	}
}
