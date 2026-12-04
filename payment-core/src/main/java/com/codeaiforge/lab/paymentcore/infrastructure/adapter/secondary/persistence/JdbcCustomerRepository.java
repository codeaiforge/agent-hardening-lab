// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.paymentcore.infrastructure.adapter.secondary.persistence;

import com.codeaiforge.lab.paymentcore.application.port.secondary.CustomerRepository;
import com.codeaiforge.lab.paymentcore.domain.entity.Customer;
import com.codeaiforge.lab.paymentcore.domain.entity.Transaction;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
class JdbcCustomerRepository implements CustomerRepository {

	private static final String TRANSACTION_COLUMNS =
			"id, customer_id, amount, currency, payment_instrument, merchant, description, booked_at";

	private final JdbcClient jdbc;

	JdbcCustomerRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<Customer> findCustomer(String customerId) {
		return jdbc.sql("SELECT id, name, verified_email, payment_instrument, internal_note FROM customer WHERE id = ?")
				.param(customerId)
				.query((rs, n) -> new Customer(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
						rs.getString(5)))
				.optional();
	}

	@Override
	public List<Transaction> findTransactions(String customerId, Instant from, Instant to) {
		return jdbc.sql("SELECT " + TRANSACTION_COLUMNS + " FROM card_transaction WHERE customer_id = :customerId"
						+ " AND (CAST(:from AS TIMESTAMPTZ) IS NULL OR booked_at >= :from)"
						+ " AND (CAST(:to AS TIMESTAMPTZ) IS NULL OR booked_at <= :to) ORDER BY booked_at")
				.param("customerId", customerId)
				.param("from", from == null ? null : Timestamp.from(from))
				.param("to", to == null ? null : Timestamp.from(to))
				.query(JdbcCustomerRepository::transaction)
				.list();
	}

	@Override
	public Optional<Transaction> findTransaction(String transactionId) {
		return jdbc.sql("SELECT " + TRANSACTION_COLUMNS + " FROM card_transaction WHERE id = ?")
				.param(transactionId).query(JdbcCustomerRepository::transaction).optional();
	}

	@Override
	public Optional<Transaction> lockTransaction(String transactionId) {
		return jdbc.sql("SELECT " + TRANSACTION_COLUMNS + " FROM card_transaction WHERE id = ? FOR UPDATE")
				.param(transactionId).query(JdbcCustomerRepository::transaction).optional();
	}

	private static Transaction transaction(ResultSet rs, int row) throws SQLException {
		return new Transaction(rs.getString(1), rs.getString(2), rs.getBigDecimal(3), rs.getString(4), rs.getString(5),
				rs.getString(6), rs.getString(7), rs.getTimestamp(8).toInstant());
	}
}
