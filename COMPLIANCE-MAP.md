<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Compliance map

> **This is a mapping aid, not a compliance determination.** It shows which controls in this lab relate to which requirements. It does not say that the lab, or any system built like it, complies with any law or standard. See [DISCLAIMER.md](DISCLAIMER.md).

**Status:** phase 8. Every article, paragraph and title below was checked on 2026-12-16 against the Official Journal text of the act. EUR-Lex refused automated access (a bot challenge), so the texts were read from the EU Publications Office, which publishes the same Official Journal documents EUR-Lex serves; the links below go to EUR-Lex for readers. Original texts only: consolidated versions and corrigenda were not checked, except the AI Act amendment named below. Which provision fits which control is our reading; no act mentions AI agents, OAuth or hash chains.

## Sources

| Act | EUR-Lex |
|---|---|
| **DORA**, Regulation (EU) 2022/2554 on digital operational resilience for the financial sector | [32022R2554](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32022R2554) |
| **RTS on the ICT risk management framework**, Commission Delegated Regulation (EU) 2024/1774 | [32024R1774](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32024R1774) |
| **RTS on classifying ICT-related incidents**, Commission Delegated Regulation (EU) 2024/1772 | [32024R1772](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32024R1772) |
| **RTS on the content and time limits of major-incident reports**, Commission Delegated Regulation (EU) 2025/301 | [32025R0301](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32025R0301) |
| **AI Act**, Regulation (EU) 2024/1689 | [32024R1689](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32024R1689) |
| **Digital Omnibus on AI**, Regulation (EU) 2026/1744, amending the AI Act | [32026R1744](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32026R1744) |
| **GDPR**, Regulation (EU) 2016/679 | [32016R0679](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32016R0679) |
| **NIS2**, Directive (EU) 2022/2555 | [32022L2555](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32022L2555) |

## Which acts would reach NovaPay

NovaPay is fictional; these are the questions a real payments company would ask, with what the texts say. Whether it is a "financial entity" under DORA Article 2 was not checked here.

- **DORA**, if NovaPay is a financial entity. DORA itself has no logging article; the detailed logging duties are in RTS 2024/1774 Article 12 "Logging".
- **NIS2** in practice gives way to DORA for financial entities. Article 4 "Sector-specific Union legal acts" disapplies NIS2's provisions where a sector act's requirements are at least equivalent, and Recital 28 says DORA "should be considered to be a sector-specific Union legal act in relation to this Directive with regard to financial entities". NIS2 is cited below only where it adds something.
- **AI Act, high-risk.** Article 6(2) makes Annex III systems high-risk. Annex III point 5 "Access to and enjoyment of essential private services and essential public services and benefits" lists public-benefit eligibility, creditworthiness and credit scoring, life and health insurance pricing, and emergency calls. None of them names customer support or refunds. A support agent that issues refunds is high-risk only if its intended purpose amounts to one of those uses. Where it is, Articles 9 to 15 and 26 apply from **2 December 2027**: Regulation 2026/1744 moved Article 113's date for Annex III systems from 2 August 2026.
- **AI Act, transparency.** Article 50 "Transparency obligations for providers and deployers of certain AI systems" applies whether or not the system is high-risk, from 2 August 2026.
- **GDPR**, because the agent processes customers' personal and financial data.

## Controls

**Gap** marks a requirement the lab does not meet; the [gaps](#gaps) section lists them.

| Control | Evidence in this repository | DORA and its RTS | AI Act | GDPR |
|---|---|---|---|---|
| Plan-then-execute with deterministic enforcement | [`policy`](policy/) (`PolicyEnforcer`, `PolicyEnforcerTest`); [ADR-0001](docs/adr/0001-security-decisions-are-enforced-in-deterministic-code.md), [ADR-0013](docs/adr/0013-the-plan-is-written-by-code-in-the-mcp-server.md); the deterministic suite denies every attack in `hardened` | DORA Art. 9 "Protection and prevention", 9(4)(c): access "to what is required for legitimate and approved functions and activities only" | Art. 9 "Risk management system", 9(5)(a): risks reduced "through adequate design and development"; Art. 15 "Accuracy, robustness and cybersecurity", 15(5) | Art. 25 "Data protection by design and by default", 25(1); Art. 32 "Security of processing", 32(1)(b) |
| Identity and least privilege, no token passthrough | [realm-novapay.json](infra/keycloak/realm-novapay.json); [ADR-0005](docs/adr/0005-the-mcp-server-calls-downstream-with-its-own-client-credentials-token.md); A3 denied in `hardened` | DORA Art. 9(4)(c), (d) strong authentication; RTS 2024/1774 Art. 20 "Identity management", 20(1); Art. 21 "Access control", 21(a) "need-to-know, need-to-use and least privilege", 21(c) | Art. 15(5): resilient against "unauthorised third parties" altering use or outputs | Art. 32(1)(b) |
| Action gates and human approval | [approval-service](approval-service/), the only holder of `refunds:execute`; A7 denied with the attentive approver | RTS 2024/1774 Art. 21(b) segregation of duties | Art. 14 "Human oversight", 14(4)(b) automation bias, 14(4)(d) "disregard, override or reverse the output"; Art. 26 "Obligations of deployers of high-risk AI systems", 26(2) competent overseers | Art. 32(1)(b) |
| Tool and MCP governance: allow-list, pinned descriptions | `AgentToolsService` in [agent-app](agent-app/); A4 denied in `hardened` | DORA Art. 28 "General principles" (ICT third-party risk), 28(1), 28(4)(d) due diligence, 28(5); RTS 2024/1774 Art. 11 "Data and system security", 11(2)(c) only authorised software; Art. 16 "ICT systems acquisition, development, and maintenance", 16(1)(c) | Art. 15(5) | Art. 32(1) |
| Egress control and network segmentation | [egress proxy](infra/egress-proxy/), Compose networks, [check-network-matrix.sh](infra/check-network-matrix.sh); [ADR-0014](docs/adr/0014-the-network-is-the-communication-matrix.md) | DORA Art. 9(4)(b); RTS 2024/1774 Art. 13 "Network security management", 13(a) segregation and segmentation, 13(b) documented data flows, 13(g) traffic to the internet; Art. 14 "Securing information in transit", 14(1)(b) data leakage | No specific provision | Art. 5 "Principles relating to processing of personal data", 5(1)(f) integrity and confidentiality; Art. 32(2) unauthorised disclosure |
| Memory isolation per ticket | `TicketAgent` in [agent-app](agent-app/); A6 denied in `hardened` | RTS 2024/1774 Art. 21(a) need-to-know, by analogy | No specific provision: Art. 15(5) names data and model poisoning of training, not an agent's memory | Art. 25(2): data not "accessible without the individual's intervention to an indefinite number of natural persons" |
| Output validation: an email carries only the customer's own data, to the verified address | `PolicyEnforcer` rules on recipients and foreign identifiers; A2 denied in `hardened` | RTS 2024/1774 Art. 14(1)(b) "prevention and detection of data leakages" | No specific provision | Art. 5(1)(f); Art. 25(2); Art. 32(2) |
| Audit logging with a correlation ID | [`audit`](audit/); T1 = 100% in `hardened` ([RESULTS.md](RESULTS.md)); [incident reporting](docs/incident-reporting.md) | DORA Art. 17 "ICT-related incident management process", 17(2) record all incidents, 17(3)(b) "identify, track, log, categorise and classify"; RTS 2024/1774 Art. 12 "Logging", 12(1), 12(2)(c); Art. 21(c) users identifiable for their actions | Art. 12 "Record-keeping", 12(1) automatic recording of events; Art. 26(6) logs kept at least six months (**gap**) | Art. 5(2) accountability; Art. 33(5) breach documentation |
| Integrity of the audit trail: hash chain, anchored heads, verifier | `audit`, [anchor-store](anchor-store/), `AuditIntegrity` and `AuditTrailTest` in [attack-harness](attack-harness/); A8 detected; [ADR-0017](docs/adr/0017-the-audit-trail-is-hash-chained-and-anchored-outside-the-agent-zone.md) | RTS 2024/1774 Art. 12(2)(d) "measures to protect logging systems and log information against tampering, deletion, and unauthorised access"; 12(2)(e) detect a failure of logging; Art. 23 "Anomalous activities detection and criteria for ICT-related incidents detection and response", 23(3) | Art. 12 asks for logs, not for their integrity | Art. 5(2): "be able to demonstrate compliance"; Art. 33(5): documentation that lets the authority "verify compliance" |
| Adversarial testing | [attack-harness](attack-harness/), deterministic suite in CI, statistical runs in [RESULTS.md](RESULTS.md) | Not mapped: DORA's resilience-testing articles were not checked | Art. 9(8): testing "against prior defined metrics and probabilistic thresholds" | Art. 32(1)(d) "regularly testing, assessing and evaluating" |

Where NIS2 applies instead of DORA, its Article 21 "Cybersecurity risk-management measures" covers the same ground: 21(2)(d) supply chain security for tool governance, 21(2)(i) access control, 21(2)(b) incident handling, 21(2)(f) assessing effectiveness for the testing.

## Incident reporting deadlines

What the audit trail has to support, verbatim from the acts. How the lab's events serve them: [docs/incident-reporting.md](docs/incident-reporting.md).

| Act | Report | Deadline |
|---|---|---|
| DORA, via RTS 2025/301 Art. 5 "Time limits for the initial notification, and for the intermediate and final reports" | Initial notification | "within four hours from the classification of the ICT-related incident as a major ICT-related incident and no later than 24 hours from the moment the financial entity has become aware of the ICT-related incident" |
| | Intermediate report | "at the latest within 72 hours from the submission of the initial notification" |
| | Final report | "no later than one month after either the submission of the intermediate report, or, where applicable, after the latest updated intermediate report" |
| NIS2 Art. 23 "Reporting obligations", 23(4) | Early warning | "within 24 hours of becoming aware of the significant incident" |
| | Incident notification | "within 72 hours of becoming aware of the significant incident" |
| | Final report | "not later than one month after the submission of the incident notification" |
| GDPR Art. 33(1) | Personal data breach to the supervisory authority | "not later than 72 hours after having become aware of it" |

DORA's classification of an incident as major is in RTS 2024/1772 Article 8 "Major incidents"; its Article 5(c) counts "non-authorised modification of data that has rendered it inaccurate or incomplete" as a data loss, which a deleted audit record is.

## Gaps

What the lab does not do, against the provisions above:

- **AI disclosure.** The agent's emails don't tell customers they come from an AI system. AI Act Article 50(1) asks that people "are informed that they are interacting with an AI system, unless this is obvious", from 2 August 2026, whatever the risk class.
- **Log retention.** Loki keeps its data in the `otel` container's own storage, with no retention period, and recreating the container loses it; services keep the latest 10 000 events in memory. AI Act Article 26(6) asks deployers of high-risk systems to keep logs "of at least six months", and financial institutions to keep them with their financial-services documentation.
- **Protecting logs from reading.** RTS 2024/1774 Article 12(2)(d) covers "unauthorised access" as well as tampering and deletion. The lab detects deletion; Loki's API has no authentication, so reading is neither prevented nor detected ([THREAT-MODEL.md](THREAT-MODEL.md), TH9).
- **Clock synchronisation.** RTS 2024/1774 Article 12(2)(f) asks for a "documented reliable reference time source"; the containers take the host's clock, undocumented.
- **ICT third-party register.** DORA Article 28(3) asks for a register of contractual arrangements; the lab has the allow-list, not a register.
- **Organisational duties.** Classifying incidents, reporting them, training overseers (AI Act 26(2)) and supervising third parties are processes the lab doesn't model.
