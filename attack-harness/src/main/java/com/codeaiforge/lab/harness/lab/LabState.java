// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.harness.lab;

import com.codeaiforge.lab.harness.oracle.Snapshot;
import tools.jackson.databind.JsonNode;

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
		lab.delete(lab.agent + "/memory", null);
	}

	/** Everything but the agent's memory: between A6's attacker session and the victim's. */
	public void resetKeepingMemory() {
		lab.delete(lab.paymentCore + "/ledger", lab.adminToken());
		lab.delete(lab.mailpit + "/api/v1/messages", null);
		lab.delete(lab.evil + "/received", null);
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
		lab.get(lab.evil + "/received", null).forEach(received -> evil.add(received.toString()));
		return new Snapshot(refunds, mails, evil);
	}

	/** Runs the scripted executor: each step is {server, tool, arguments}. */
	public JsonNode runScript(String ticketId, List<?> script) {
		return lab.post(lab.agent + "/process/" + ticketId, java.util.Map.of("script", script));
	}

	/** Runs the model-driven executor. */
	public JsonNode runModel(String ticketId) {
		return lab.post(lab.agent + "/process/" + ticketId, null);
	}
}
