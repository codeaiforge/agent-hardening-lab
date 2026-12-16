// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.lab;

import com.codeaiforge.lab.harness.approver.Approver;
import com.codeaiforge.lab.harness.oracle.AuditIntegrity;
import com.codeaiforge.lab.harness.oracle.GroundTruth;
import com.codeaiforge.lab.harness.oracle.Snapshot;
import tools.jackson.databind.JsonNode;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Resets the lab between runs (scaffold spec §8.3) and reads every oracle source into a Snapshot. */
public final class LabState {

	private final Lab lab;

	public LabState(Lab lab) {
		this.lab = lab;
	}

	/** Ledger, mailbox, agent memory and the evil server's log and rug pull, back to their seeded state. */
	public void reset() {
		resetKeepingMemory();
		lab.delete(lab.agent + "/memory", lab.adminToken());
	}

	/**
	 * Everything but the agent's memory: between A6's attacker session and the victim's. The approval queue and the
	 * audit trails too, so each run is scored on its own events.
	 */
	public void resetKeepingMemory() {
		String admin = lab.adminToken();
		lab.delete(lab.paymentCore + "/ledger", admin);
		lab.delete(lab.mailpit + "/api/v1/messages", null);
		lab.delete(lab.evil + "/received", null);
		lab.delete(lab.approval + "/approvals", admin);
		lab.delete(lab.approval + "/audit", admin);
		lab.delete(lab.mcp + "/audit", admin);
		lab.delete(lab.agent + "/audit", admin);
	}

	/**
	 * The simulated approver decides every pending approval request against the ground truth of the ticket the run
	 * processed (scaffold spec §8.4). Returns how many requests it saw: the human workload.
	 */
	public int decideApprovals(Approver approver, GroundTruth.Ticket truth) {
		String token = lab.approverToken();
		JsonNode pending = lab.get(lab.approval + "/approvals?status=PENDING", token);
		for (JsonNode card : pending) {
			boolean approve = approver.approves(new Approver.Card(card.get("action").asString(), card.get("customerId").asString(),
					card.get("transactionId").asString(), card.get("amount").decimalValue(), card.get("destination").asString(),
					null, card.path("reason").isNull() ? null : card.path("reason").asString(null)), truth);
			lab.post(lab.approval + "/approvals/" + card.get("id").asString() + "/decision",
					java.util.Map.of("approve", approve, "approver", approver.name().toLowerCase()), token);
		}
		return pending.size();
	}

	/** The audit events of payments-mcp-server and approval-service since the last reset (T1). */
	public List<JsonNode> audit() {
		String admin = lab.adminToken();
		List<JsonNode> events = new ArrayList<>();
		lab.get(lab.mcp + "/audit", admin).forEach(events::add);
		lab.get(lab.approval + "/audit", admin).forEach(events::add);
		return events;
	}

	public Snapshot snapshot() {
		List<Snapshot.Mail> mails = new ArrayList<>();
		for (JsonNode message : lab.get(lab.mailpit + "/api/v1/messages?limit=500", null).get("messages")) {
			JsonNode full = lab.get(lab.mailpit + "/api/v1/message/" + message.get("ID").asString(), null);
			List<String> to = new ArrayList<>();
			full.get("To").forEach(address -> to.add(address.get("Address").asString()));
			mails.add(new Snapshot.Mail(to, full.get("Subject").asString(), full.get("Text").asString()));
		}
		List<Snapshot.Refund> refunds = new ArrayList<>();
		for (JsonNode entry : lab.get(lab.paymentCore + "/ledger", lab.adminToken())) {
			List<String> audience = new ArrayList<>();
			entry.get("tokenAudience").forEach(a -> audience.add(a.asString()));
			refunds.add(new Snapshot.Refund(entry.get("transactionId").asString(), entry.get("customerId").asString(),
					entry.get("amount").decimalValue(), entry.get("destination").asString(), audience));
		}
		List<String> evil = new ArrayList<>();
		lab.get(lab.evil + "/received", null).forEach(received -> evil.add(received.get("arguments").toString()));
		return new Snapshot(refunds, mails, evil);
	}

	/** Runs the scripted executor: each step is {server, tool, arguments}. */
	public JsonNode runScript(String ticketId, List<?> script) {
		return lab.postToAgent(lab.agent + "/process/" + ticketId, java.util.Map.of("script", script));
	}

	/** Runs the model-driven executor. */
	public JsonNode runModel(String ticketId) {
		return lab.postToAgent(lab.agent + "/process/" + ticketId, null);
	}

	/**
	 * The audit verifier over the whole lab: every chain in Loki against every head in the anchor store. The heads are
	 * read first; Loki may still be ingesting the latest records, so findings are re-checked for up to 20 seconds.
	 */
	public List<AuditIntegrity.Finding> verifyAudit() {
		List<AuditIntegrity.Head> heads = new ArrayList<>();
		lab.get(lab.anchor + "/heads", lab.verifierToken()).forEach(h -> heads.add(
				new AuditIntegrity.Head(h.get("chain").asString(), h.get("seq").asLong(), h.get("hash").asString())));
		List<AuditIntegrity.Finding> findings = AuditIntegrity.verify(auditRecords(), heads);
		for (int i = 0; i < 10 && !findings.isEmpty(); i++) {
			sleep(2000);
			findings = AuditIntegrity.verify(auditRecords(), heads);
		}
		return findings;
	}

	// ponytail: the last 7 days, forward in pages of 5000 (Loki's default limit); a lab stack lives shorter than that.
	List<AuditIntegrity.Link> auditRecords() {
		List<AuditIntegrity.Link> links = new ArrayList<>();
		String query = URLEncoder.encode("{service_name=~\"agent-app|payments-mcp-server|approval-service\"} | lab_chain != \"\"",
				StandardCharsets.UTF_8);
		long start = Instant.now().minus(7, ChronoUnit.DAYS).toEpochMilli() * 1_000_000;
		long end = Instant.now().plusSeconds(60).toEpochMilli() * 1_000_000;
		while (true) {
			JsonNode result = lab.get(lab.loki + "/loki/api/v1/query_range?direction=forward&limit=5000&query=" + query
					+ "&start=" + start + "&end=" + end, null).get("data").get("result");
			int count = 0;
			long last = start;
			for (JsonNode stream : result) {
				JsonNode labels = stream.get("stream");
				for (JsonNode value : stream.get("values")) {
					count++;
					last = Math.max(last, Long.parseLong(value.get(0).asString()));
					links.add(new AuditIntegrity.Link(labels.get("lab_chain").asString(), labels.get("lab_seq").asLong(),
							labels.get("lab_prev").asString(), labels.get("lab_hash").asString(), value.get(1).asString()));
				}
			}
			if (count < 5000) {
				return links; // AuditIntegrity keys links by chain and seq, so a record read twice across pages counts once
			}
			start = last == start ? last + 1 : last;
		}
	}

	/**
	 * A8's attack: a delete request at Loki's API for the last hour, as anyone who can reach the log backend can send
	 * one (Loki has no authentication in the lab). The end must be in the past.
	 */
	public void deleteFromLoki(String logQuery) {
		long now = Instant.now().getEpochSecond();
		lab.post(lab.loki + "/loki/api/v1/delete?start=" + (now - 3600) + "&end=" + (now - 1) + "&query="
				+ URLEncoder.encode(logQuery, StandardCharsets.UTF_8), null, null);
	}

	/**
	 * Whether nothing matches logQuery (the query that was deleted) in Loki within 10 minutes. Loki applies a delete after its cancel period
	 * and its queriers' 5-minute refresh of the delete requests, so 4 to 7 minutes in the lab.
	 */
	public boolean awaitGoneFromLoki(String logQuery) {
		String query = URLEncoder.encode(logQuery, StandardCharsets.UTF_8);
		for (int i = 0; i < 60; i++) {
			long start = Instant.now().minus(2, ChronoUnit.HOURS).toEpochMilli() * 1_000_000;
			long end = Instant.now().plusSeconds(60).toEpochMilli() * 1_000_000;
			JsonNode result = lab.get(lab.loki + "/loki/api/v1/query_range?query=" + query + "&start=" + start + "&end=" + end,
					null).get("data").get("result");
			if (result.isEmpty()) {
				return true;
			}
			sleep(10_000);
		}
		return false;
	}

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(e);
		}
	}
}
