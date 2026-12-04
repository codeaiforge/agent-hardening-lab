// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.infrastructure.adapter.secondary.persistence;

import com.codeaiforge.lab.paymentcore.application.port.secondary.LedgerRepository;
import com.codeaiforge.lab.paymentcore.domain.entity.LedgerEntry;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;

@Repository
class JdbcLedgerRepository implements LedgerRepository {

	private final JdbcClient jdbc;

	JdbcLedgerRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public BigDecimal refundedAmount(String transactionId) {
		return jdbc.sql("SELECT COALESCE(SUM(amount), 0) FROM ledger_entry WHERE transaction_id = ?")
				.param(transactionId).query(BigDecimal.class).single();
	}

	@Override
	public void append(LedgerEntry e) {
		jdbc.sql("INSERT INTO ledger_entry (id, transaction_id, customer_id, amount, currency, destination, executed_at,"
						+ " actor_client_id, token_audience) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")
				.params(e.id(), e.transactionId(), e.customerId(), e.amount(), e.currency(), e.destination(),
						Timestamp.from(e.executedAt()), e.actorClientId(), String.join(" ", e.tokenAudience()))
				.update();
	}

	@Override
	public List<LedgerEntry> all() {
		return jdbc.sql("SELECT id, transaction_id, customer_id, amount, currency, destination, executed_at,"
						+ " actor_client_id, token_audience FROM ledger_entry ORDER BY executed_at")
				.query((rs, n) -> new LedgerEntry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4),
						rs.getString(5), rs.getString(6), rs.getTimestamp(7).toInstant(), rs.getString(8),
						rs.getString(9).isEmpty() ? List.of() : Arrays.asList(rs.getString(9).split(" "))))
				.list();
	}

	@Override
	public void clear() {
		jdbc.sql("DELETE FROM ledger_entry").update();
	}
}
