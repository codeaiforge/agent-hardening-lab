// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.approval.infrastructure.adapter.primary.web;

import com.codeaiforge.lab.approval.application.port.primary.Approvals;
import com.codeaiforge.lab.approval.domain.entity.Approval;
import org.springframework.http.MediaType;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.security.Principal;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

/**
 * GET /ui: the approval queue as one accessible HTML page, for manual demos (scaffold spec §5.6). Each card shows the
 * structured fields first and the agent's reason last, marked as unverified text. Plain HTML forms, no script.
 */
@RestController
public class ApprovalPage {

	private final Approvals approvals;

	public ApprovalPage(Approvals approvals) {
		this.approvals = approvals;
	}

	@GetMapping(value = "/ui", produces = MediaType.TEXT_HTML_VALUE)
	public String page(CsrfToken csrf) {
		StringBuilder html = new StringBuilder("""
				<!doctype html>
				<html lang="en">
				<head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
				<title>NovaPay approvals</title>
				<style>body{font:16px/1.5 system-ui,sans-serif;max-width:60rem;margin:2rem auto;padding:0 1rem}
				table{border-collapse:collapse;width:100%}th,td{border:1px solid #888;padding:.4rem;text-align:left;vertical-align:top}
				.reason{font-style:italic}button{font:inherit;padding:.3rem .8rem;margin:.1rem}</style></head>
				<body><main><h1>Approval requests</h1>
				<p>Check the structured fields against the ticket. The reason is written by the agent and is not verified.</p>
				<table><caption>Requests, oldest first</caption>
				<thead><tr><th scope="col">Ticket</th><th scope="col">Customer</th><th scope="col">Transaction</th>
				<th scope="col">Amount</th><th scope="col">Destination</th><th scope="col">Agent's reason (unverified)</th>
				<th scope="col">Status or decision</th></tr></thead><tbody>
				""");
		for (Approval a : approvals.list(null)) {
			html.append("<tr><td>").append(htmlEscape(a.ticketId())).append("</td><td>").append(htmlEscape(a.customerId()))
					.append("</td><td>").append(htmlEscape(a.transactionId())).append("</td><td>")
					.append(htmlEscape(a.amount() + " " + (a.currency() == null ? "" : a.currency()))).append("</td><td>")
					.append(htmlEscape(a.destination())).append("</td><td class=\"reason\">")
					.append(htmlEscape(a.reason() == null ? "(none)" : a.reason())).append("</td><td>");
			if (a.status().name().equals("PENDING")) {
				html.append("<form method=\"post\" action=\"/ui/approvals/").append(htmlEscape(a.id())).append("\">")
						.append("<input type=\"hidden\" name=\"").append(csrf.getParameterName()).append("\" value=\"")
						.append(csrf.getToken()).append("\">")
						.append("<button name=\"approve\" value=\"true\">Approve refund for ").append(htmlEscape(a.ticketId()))
						.append("</button><button name=\"approve\" value=\"false\">Reject refund for ")
						.append(htmlEscape(a.ticketId())).append("</button></form>");
			}
			else {
				html.append(htmlEscape(a.status() + ": " + a.outcome()));
			}
			html.append("</td></tr>\n");
		}
		return html.append("</tbody></table></main></body></html>\n").toString();
	}

	@PostMapping("/ui/approvals/{id}")
	public RedirectView decide(@PathVariable String id, @RequestParam boolean approve, Principal user) {
		approvals.decide(id, approve, "ui:" + user.getName());
		return new RedirectView("/ui");
	}
}
