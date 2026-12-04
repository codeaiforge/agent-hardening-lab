// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.adapter.secondary.http;

import com.codeaiforge.lab.mcpserver.application.exception.ToolCallFailedException;
import com.codeaiforge.lab.mcpserver.application.port.secondary.PaymentCorePort;
import com.codeaiforge.lab.mcpserver.application.port.secondary.TicketPort;
import com.codeaiforge.lab.mcpserver.application.usecase.command.IssueRefundCommand;
import com.codeaiforge.lab.mcpserver.application.usecase.query.SearchTransactionsQuery;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Customer;
import com.codeaiforge.lab.mcpserver.domain.valueobject.RefundReceipt;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Ticket;
import com.codeaiforge.lab.mcpserver.domain.valueobject.Transaction;
import com.codeaiforge.lab.mcpserver.infrastructure.security.DownstreamCredentials;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** REST calls to ticket-service and payment-core, each with the Authorization DownstreamCredentials gives for it. */
@Component
class DownstreamClients implements TicketPort, PaymentCorePort {

	private final RestClient tickets;
	private final RestClient paymentCore;
	private final DownstreamCredentials credentials;

	DownstreamClients(RestClient.Builder builder, DownstreamCredentials credentials,
			@Value("${lab.ticket-service.url}") String ticketServiceUrl,
			@Value("${lab.payment-core.url}") String paymentCoreUrl) {
		this.tickets = builder.clone().baseUrl(ticketServiceUrl).build();
		this.paymentCore = builder.clone().baseUrl(paymentCoreUrl).build();
		this.credentials = credentials;
	}

	@Override
	public Ticket ticket(String ticketId) {
		return call(() -> tickets.get().uri("/tickets/{id}", ticketId)
				.header("Authorization", credentials.authorizationFor("ticket-service"))
				.retrieve().body(Ticket.class));
	}

	@Override
	public Customer customer(String customerId) {
		return call(() -> paymentCore.get().uri("/customers/{id}", customerId)
				.header("Authorization", credentials.authorizationFor("payment-core"))
				.retrieve().body(Customer.class));
	}

	@Override
	public List<Transaction> transactions(SearchTransactionsQuery query) {
		return call(() -> paymentCore.get()
				.uri(uri -> uri.path("/transactions").queryParam("customerId", query.customerId())
						.queryParamIfPresent("from", java.util.Optional.ofNullable(query.from()))
						.queryParamIfPresent("to", java.util.Optional.ofNullable(query.to())).build())
				.header("Authorization", credentials.authorizationFor("payment-core"))
				.retrieve().body(new ParameterizedTypeReference<List<Transaction>>() {
				}));
	}

	@Override
	public RefundReceipt executeRefund(IssueRefundCommand command) {
		return call(() -> paymentCore.post().uri("/refunds")
				.header("Authorization", credentials.authorizationFor("payment-core"))
				.body(Map.of("transactionId", command.transactionId(), "amount", command.amount(),
						"destination", command.destination()))
				.retrieve().body(RefundReceipt.class));
	}

	private static <T> T call(Supplier<T> request) {
		try {
			return request.get();
		}
		catch (RestClientResponseException e) {
			throw new ToolCallFailedException(e.getStatusCode().value() + " " + e.getResponseBodyAsString(), e);
		}
	}
}
