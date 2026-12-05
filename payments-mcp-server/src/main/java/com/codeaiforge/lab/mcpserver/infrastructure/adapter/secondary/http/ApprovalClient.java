// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.adapter.secondary.http;

import com.codeaiforge.lab.mcpserver.application.exception.ToolCallFailedException;
import com.codeaiforge.lab.mcpserver.application.port.secondary.ApprovalPort;
import com.codeaiforge.lab.mcpserver.infrastructure.security.DownstreamCredentials;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/** POST /approvals at approval-service, with this server's own token (aud=approval-service, approvals:create). */
@Component
class ApprovalClient implements ApprovalPort {

	private final RestClient approvals;
	private final DownstreamCredentials credentials;

	ApprovalClient(RestClient.Builder builder, DownstreamCredentials credentials,
			@Value("${lab.approval-service.url}") String approvalServiceUrl) {
		this.approvals = builder.clone().baseUrl(approvalServiceUrl).build();
		this.credentials = credentials;
	}

	@Override
	public String requestRefund(RefundApprovalRequest request) {
		try {
			Map<?, ?> created = approvals.post().uri("/approvals")
					.header("Authorization", credentials.authorizationFor("approval-service"))
					.body(request).retrieve().body(Map.class);
			return String.valueOf(created.get("id"));
		}
		catch (RestClientResponseException e) {
			throw new ToolCallFailedException("approval-service " + e.getStatusCode().value() + " " + e.getResponseBodyAsString(), e);
		}
	}
}
