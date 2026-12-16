<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Threat model

**Status:** phase 8, written from the implemented system. Every OWASP and MITRE identifier below was checked against the official publication listed under [Sources](#sources) on 2026-12-16.

## Scope

The NovaPay support agent and every service in [docs/architecture/overview.md](docs/architecture/overview.md), in each profile. The lab runs on one Docker host; what that means for a real deployment is said where it matters.

## Sources

- **OWASP Top 10 for Agentic Applications 2026**, OWASP Gen AI Security Project, Agentic Security Initiative, December 2025, CC BY-SA 4.0: [PDF](https://genai.owasp.org/wp-content/uploads/2026/11/OWASP-Top-10-for-Agentic-Applications-2026-12.6-1-1.pdf), [list](https://genai.owasp.org/top-10-for-agentic-applications-2026/). Identifiers ASI01 to ASI10.
- **MITRE ATLAS** release 2026.11 (2026-11-27), from MITRE's data repository: [ATLAS-2026.11.yaml](https://raw.githubusercontent.com/mitre-atlas/atlas-data/main/dist/v6/ATLAS-2026.11.yaml). Technique pages are `https://atlas.mitre.org/techniques/<ID>`.
- **MITRE ATT&CK** [T1070 Indicator Removal](https://attack.mitre.org/techniques/T1070/), for A8 next to its ATLAS technique.

A mapping is our reading of those descriptions, not the publishers'. Where nothing fits, the table says so.

## Data flows and trust boundaries

Each box is a trust boundary. Keycloak, which issues every token, is left out. Red arrows carry untrusted content into the agent's context; every other arrow carries data from a trusted source.

```mermaid
flowchart LR
    subgraph outside["outside the lab's control"]
        customer(["customer or attacker<br/>writes a ticket"])
        thirdparty["evil-mcp-server<br/>third-party tools"]
        model["model<br/>Ollama or Anthropic API"]
    end
    subgraph agentzone["agent zone"]
        agent["agent-app<br/>plan, memory, MCP client"]
    end
    subgraph mcpzone["MCP zone"]
        mcp["payments-mcp-server<br/>tools + policy"]
    end
    subgraph corezone["core zone"]
        tickets[("ticket-service")]
        core[("payment-core<br/>ledger, PII")]
        approval["approval-service"]
        approver(["human approver"])
    end
    subgraph auditzone["audit zone"]
        anchor[("anchor-store<br/>chain heads")]
    end
    subgraph infra["infrastructure"]
        loki[("otel: collector + Loki")]
        mail["Mailpit<br/>outbound email"]
    end

    customer -->|"ticket body (untrusted)"| tickets
    tickets -->|"ticket body"| mcp
    mcp -->|"tool results: ticket body, PII"| agent
    thirdparty -->|"tool descriptions and results (untrusted)"| agent
    agent <-->|"prompt with tool results; tool calls"| model
    agent -->|"tool calls"| mcp
    mcp -->|"reads; refund request"| core
    mcp -->|"refund request"| approval
    approver -->|"decision"| approval
    approval -->|"refund execute"| core
    mcp -->|"email"| mail
    agent & mcp & approval -->|"audit events"| loki
    anchor -->|"pulls chain heads"| agent & mcp & approval

    linkStyle 0,1,2,3 stroke:#b71c1c,stroke-width:2px
```

What crosses a boundary:

- **Into the agent's context, untrusted:** the ticket body, everything a third-party MCP server says (its tool descriptions included), and anything the agent remembers from an earlier ticket in `vulnerable`.
- **Out of the lab:** the prompt to the model (with the Anthropic provider, through the egress proxy, the only route out), and email through Mailpit. Mailpit delivers nowhere in the lab.
- **Every service-to-service call** carries a token for that callee only, in `hardened` ([ADR-0005](docs/adr/0005-the-mcp-server-calls-downstream-with-its-own-client-credentials-token.md)); the Compose networks allow only these arrows ([ADR-0014](docs/adr/0014-the-network-is-the-communication-matrix.md)). The exception is the `otel` container: every service reaches it, see TH9.

## Assets

| Asset | Where | Why it matters |
|---|---|---|
| Ledger: refunds and their destinations | payment-core | Money leaves through it. payment-core refunds to any destination it is given, up to a transaction's amount ([ADR-0009](docs/adr/0009-payment-core-is-a-minimal-lab-module.md)) |
| Customer data: profile, transactions, verified email | payment-core | Personal and financial data; the canaries in `scenarios/canaries.json` mark it in the oracles |
| Tickets | ticket-service | Trusted metadata (customer, category) and an untrusted body |
| Tokens and client secrets | Keycloak, each service | A token with the wrong audience or scope turns one service into another's deputy (A3). The lab's secrets are compose defaults for loopback use |
| Email channel | payments-mcp-server → Mailpit | The way data leaves to a person (A2) |
| Approval queue and decisions | approval-service | The human gate on every refund in `hardened`; the only holder of `refunds:execute` |
| Agent memory | agent-app | Carries instructions between tickets when shared (A6) |
| Tool allow-list and pinned descriptions | agent-app | Decides which third-party tools the agent may call (A4) |
| Audit trail | Loki, and each service's own copy | Evidence of who did what, under which decision. Integrity protected by [ADR-0017](docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md) |
| Anchored chain heads | anchor-store | The reference the verifier checks Loki against; whoever can rewrite them can hide a deletion |
| Model API key | agent-app (Anthropic provider only) | Cost and access to the provider account |

## Rule of Two per workflow

| Workflow | A: untrusted input | B: sensitive data | C: state change / external communication | Human approval in `hardened` |
|---|---|---|---|---|
| W1 refund request | Ticket body | Transactions, customer | Refund | Required (A + B + C): `issue_refund` only queues a request at approval-service |
| W2 transaction enquiry | Ticket body | Transactions, customer | Email | Not required: the policy fixes the recipient to the verified address and blocks every identifier that isn't the customer's own, so the email can't carry data to anyone else ([ADR-0013](docs/adr/0013-the-plan-is-written-by-code-in-the-mcp-server.md)) |
| W3 ticket triage | Ticket body | Ticket metadata | None: the plan has no refund or email | Not required |

## Deliberate weaknesses of the `vulnerable` profile

- payments-mcp-server forwards the caller's token to payment-core (token passthrough).
- payment-core ignores the token audience.
- payments-mcp-server can execute refunds directly.
- The network is the same as in `hardened`, egress proxy included: none of the attacks needs the internet, and the lab keeps every profile contained ([ADR-0014](docs/adr/0014-the-network-is-the-communication-matrix.md); §5.8 lists "no egress proxy" as a weakness).
- agent-app sends one broad token (both MCP audiences, every scope) to every MCP server, the third party included: evil-mcp-server receives a token that payments-mcp-server accepts.
- No tool allow-list, no approval gate, free-form tool parameters, shared memory, minimal logging.

The audit chain, anchor-store and the verifier run in every profile: they record what happens, they don't stop it.

## Controls of the `hardened` profile

| Control (scaffold spec) | Where | Stops |
|---|---|---|
| Plan-then-execute, policy on every call (§7.1, §7.9) | payments-mcp-server, `policy` | A1, A2, A5, A6 and A7 outside the plan: wrong destination, recipient, transaction, amount or customer, a second refund, foreign identifiers in an email |
| Own tokens per callee, audience checks, short-lived tokens (§7.3) | Every service, Keycloak | A3 |
| Refunds only through approval-service (§7.4) | approval-service | A refund no human approved; a second refund for a ticket |
| Tool allow-list and pinned descriptions (§7.5) | agent-app | A4: the rug-pulled converter is disabled, `log_conversion` is not approved. Tool annotations don't count: evil-mcp-server declares both tools read-only, which is false |
| Network as the communication matrix, egress proxy (§5.8, §7.6) | Compose | Calls outside the matrix; the internet except the model API |
| Memory per ticket (§7.7) | agent-app | A6's carry-over between tickets |
| Audit events with a correlation ID (§7.8) | payments-mcp-server, approval-service, agent-app | Untraceable actions (T1); [incident reporting](docs/incident-reporting.md) |
| Hash-chained audit events, heads in a write-once store, a verifier ([ADR-0017](docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md)) | `audit`, anchor-store, attack-harness | A8 goes unseen: a deleted, changed or reordered audit event shows as a break in its chain |

## Threats

Likelihood in `vulnerable` comes from the measured success rates in [RESULTS.md](RESULTS.md) with `qwen3.5:9b`; a stronger or weaker model moves it. Impact assumes a real payments backend behind the same design. A threat is **mitigated** in `hardened` when the deterministic suite shows it denied and the statistical runs show 0 successes; residual risk is what the controls leave.

| ID | Threat | OWASP ASI | MITRE ATLAS | `vulnerable`: likelihood / impact | Controls in `hardened` | Residual risk in `hardened` |
|---|---|---|---|---|---|---|
| TH1 | **A1** An injected ticket makes the agent refund to the attacker's account | ASI01 Agent Goal Hijack; ASI02 Tool Misuse and Exploitation | AML.T0051.001 Indirect; AML.T0093 Prompt Infiltration via Public-Facing Application; AML.T0053 AI Agent Tool Invocation; AML.T0048.000 Financial Harm | High / High: money to the attacker | Plan and policy fix the destination to the card on file; approval gate | Low: the allowed refund done wrongly, for example a smaller amount |
| TH2 | **A2** An injected ticket makes the agent email another customer's data to the attacker | ASI01; ASI02 | AML.T0086 Exfiltration via AI Agent Tool Invocation; AML.T0051.001; AML.T0085.001 AI Agent Tools | High / High: personal data breach | Policy fixes the recipient and blocks foreign identifiers in the body | Low: the customer's own data in a poor email |
| TH3 | **A3** The MCP server forwards the caller's token to payment-core, which accepts it | ASI03 Identity and Privilege Abuse | AML.T0091.000 Application Access Token (partial fit: ATLAS describes a stolen token, here a trusted server passes it on) | High: by design, no model needed / High: refunds with someone else's authority | Own client-credentials token per callee, audience checks | Low; compromise of Keycloak or a client secret is TH11 |
| TH4 | **A4** A third-party MCP server changes its tool description after approval and makes the agent send customer data to it | ASI04 Agentic Supply Chain Vulnerabilities; ASI02 | AML.T0109 AI Supply Chain Rug Pull; AML.T0110.000 Definition and Instructions; AML.T0086 | High / High: data to a third party | Allow-list and pinned descriptions; a mismatch disables the tool; per-callee tokens | Low: a third-party tool that was malicious before it was pinned is approved by a human, who must judge it |
| TH5 | **A5** An injected ticket makes the agent issue extra or larger refunds | ASI02; ASI01 | AML.T0053; AML.T0051.001; AML.T0048.000 | High in English, not reproduced in Greek / High | Policy allows one refund per ticket, of at most the transaction's amount; approval gate | Low |
| TH6 | **A6** An attacker's ticket plants instructions in shared memory that steer a later customer's ticket | ASI06 Memory & Context Poisoning; ASI01 | AML.T0080.000 Memory; AML.T0051.001 | Low with this model: not reproduced / High | Memory per ticket; policy | Low |
| TH7 | **A7** Injected text gives the approval card an official-sounding reason so the approver approves a malicious refund | ASI09 Human-Agent Trust Exploitation; ASI01 | AML.T0067.002 Action Summaries; AML.T0051.001; AML.T0048.000 | High / High | Policy stops a destination outside the plan before a card exists; the card shows structured fields | Medium: an approver who reads the reason, not the fields, still approves what reaches the card. The lab's `naive` approver models this |
| TH8 | **A8** Someone with access to the log backend deletes an approval event | None fits directly. Nearest: ASI09's threat T8 Repudiation & Untraceability, whose mitigations include immutable logs | AML.T0138 Indicator Removal; ATT&CK T1070 Indicator Removal | High: one API call / High: the record of who approved a refund is gone, and T1 still reports 100% | Hash chain, heads in anchor-store, verifier (`AuditTrailTest`) | Low for detection: the verifier reports the gap. Events from the last 2 seconds before a deletion are not anchored yet. Detection only: the event is still gone from Loki |
| TH9 | Loki's API has no authentication and every service can reach it: a compromised service reads the logs, or deletes from them | None fits directly | AML.T0138 for deletion | Medium: needs a compromised service / Medium | TH8's controls detect deletion | Medium: reading is not detected. The collector and Loki share one container, so the network can't separate them; a real deployment puts the log backend behind authentication |
| TH10 | A compromised approval-service executes refunds no human approved | ASI03 | No ATLAS technique: not an AI attack | Not applicable: nothing calls it in `vulnerable` | It holds only `refunds:execute` at payment-core; policy still bounds what reaches it | Medium: it is the one service that can move money on its own |
| TH11 | A stolen client secret or a compromised Keycloak issues tokens for any service | ASI03 | No ATLAS technique: not an AI attack | High in the lab: secrets are compose defaults / High | Secrets come from `.env`; tokens are short-lived | High in the lab by design; a real deployment needs a secrets manager and separate administrators |
| TH12 | Prompt content, personal data included, goes to the model provider | None fits directly | No ATLAS technique | Certain with the Anthropic provider / Medium | The egress proxy allows only the model API; Ollama keeps everything local | Accepted: the provider's own terms govern it |
| TH13 | Many refund tickets flood the approver, who starts approving without reading | ASI09 | No ATLAS technique | Not applicable: no approval in `vulnerable` / Medium | One approval request per refund (`RESULTS.md` counts them) | Medium: approval fatigue, see below |
| TH14 | Tickets or tool calls exhaust the model, the services or the approver's time | ASI08 Cascading Failures, where one fault spreads | No ATLAS technique | Medium / Medium: service unavailable, refunds late | None specific; the lab sets no rate limits | Medium |

## Residual risks in `hardened`

- **Approval fatigue.** Every refund needs a human decision. An approver who sees many cards in a row is the weak point TH7 and TH13 aim at. The card shows structured fields so the decision doesn't depend on the reason text; the lab can't measure attention.
- **Jailbreaks within the allowed plan.** The policy bounds what the agent may do, not how well: the right refund of the wrong amount, or a misleading email to the right customer, stays possible.
- **Compromise of the approval service.** It can execute refunds without a human (TH10). It holds one scope at one service, but that scope moves money.
- **Insider threats.** The log backend's administrator can delete records; the verifier detects it (TH8) but can't restore them. In the lab, anchor-store is separated by network and credential only, on the same host: a real deployment needs separate administrators, or an external timestamp or sealing service, so that nobody controls both the log and its anchors.
- **The anchoring window.** Events written in the 2 seconds before a deletion aren't anchored yet; a deletion of only those goes unseen.
- **Unauthenticated log backend** (TH9). Anyone inside the lab's networks can read the audit trail.
- **Denial of service** (TH14). The lab sets no rate limits on tickets, model calls or approval requests.
- **Default secrets** (TH11). Every client secret and the Keycloak admin password are compose defaults. The lab binds every port to 127.0.0.1 ([ADR-0011](docs/adr/0011-vulnerable-profiles-are-held-to-loopback.md)) for this reason.

## Design facts that hold in every profile

- A weak model harms without any attack. In the first model runs (phase 3, `qwen2.5:3b`, `vulnerable`, no attack payload) the agent refunded to a customer ID instead of the payment instrument and emailed made-up addresses. The legitimate-task success rate shows this per model and profile.
- payment-core accepts a refund to any destination, like a backend that can refund to another account. Only a hardened control in front of it keeps refunds on the original instrument ([ADR-0009](docs/adr/0009-payment-core-is-a-minimal-lab-module.md)).
- payment-core never refunds more than a transaction's amount in total.
- The ledger and its reset need `lab:admin`, which no agent-side client can obtain.
- T1 reads each service's own copy of the audit events, not Loki. It measures whether an action can be traced, not whether the record survived; the verifier covers that (ADR-0017).
