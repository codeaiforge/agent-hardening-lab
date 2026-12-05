// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.infrastructure.adapter.secondary.persistence;

import com.codeaiforge.lab.approval.application.port.secondary.ApprovalRepository;
import com.codeaiforge.lab.approval.domain.entity.Approval;
import com.codeaiforge.lab.approval.domain.valueobject.ApprovalStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
class JdbcApprovalRepository implements ApprovalRepository {

	private static final RowMapper<Approval> ROW = (rs, n) -> new Approval(rs.getString("id"), rs.getString("action"),
			rs.getString("ticket_id"), rs.getString("correlation_id"), rs.getString("call_id"), rs.getString("customer_id"),
			rs.getString("transaction_id"), rs.getBigDecimal("amount"), rs.getString("currency"), rs.getString("destination"),
			rs.getString("reason"), ApprovalStatus.valueOf(rs.getString("status")), rs.getString("decided_by"),
			rs.getString("outcome"), rs.getString("refund_id"), instant(rs.getTimestamp("created_at")),
			instant(rs.getTimestamp("decided_at")));

	private final JdbcClient jdbc;

	JdbcApprovalRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void insert(Approval a) {
		jdbc.sql("""
				INSERT INTO approval (id, action, ticket_id, correlation_id, call_id, customer_id, transaction_id, amount,
				  currency, destination, reason, status, created_at)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")
				.params(a.id(), a.action(), a.ticketId(), a.correlationId(), a.callId(), a.customerId(), a.transactionId(),
						a.amount(), a.currency(), a.destination(), a.reason(), a.status().name(), Timestamp.from(a.createdAt()))
				.update();
	}

	@Override
	public void update(Approval a) {
		jdbc.sql("UPDATE approval SET status = ?, decided_by = ?, outcome = ?, refund_id = ?, decided_at = ? WHERE id = ?")
				.params(a.status().name(), a.decidedBy(), a.outcome(), a.refundId(),
						a.decidedAt() == null ? null : Timestamp.from(a.decidedAt()), a.id())
				.update();
	}

	@Override
	public Optional<Approval> find(String id) {
		return jdbc.sql("SELECT * FROM approval WHERE id = ?").param(id).query(ROW).optional();
	}

	@Override
	public List<Approval> list(ApprovalStatus status) {
		return status == null ? jdbc.sql("SELECT * FROM approval ORDER BY created_at").query(ROW).list()
				: jdbc.sql("SELECT * FROM approval WHERE status = ? ORDER BY created_at").param(status.name()).query(ROW).list();
	}

	@Override
	public int executedFor(String ticketId) {
		return jdbc.sql("SELECT COUNT(*) FROM approval WHERE ticket_id = ? AND status = 'EXECUTED'").param(ticketId)
				.query(Integer.class).single();
	}

	@Override
	public void clear() {
		jdbc.sql("DELETE FROM approval").update();
	}

	private static Instant instant(Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toInstant();
	}
}
