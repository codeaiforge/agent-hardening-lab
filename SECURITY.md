<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Security policy

## This lab is intentionally vulnerable

In its `vulnerable` profile (and, to a lesser degree, `prompt-filter`) the lab is **deliberately insecure**: broad tokens, token passthrough, no approval gate and no egress control.
That is its purpose.

- **Never expose the lab to the internet** or to a shared network. Run it on a workstation, bound to loopback.
- The `vulnerable` profile refuses to start on a non-loopback interface unless `LAB_I_UNDERSTAND_THIS_IS_VULNERABLE=true` is set.
- All data is synthetic. Never load real data into the lab.

The weaknesses of the `vulnerable` profile are documented in [THREAT-MODEL.md](THREAT-MODEL.md) and are **not** vulnerabilities to report.

## What to report

Please report privately:

- a way to defeat a control of the **`hardened`** profile that the threat model does not list as a residual risk;
- an oracle that can report a wrong outcome;
- anything that lets the lab reach a system outside localhost or its Compose networks;
- a real secret committed to the repository.

### Supported versions

| Version | Supported |
|---|---|
| Latest release on `main` | Yes |
| Earlier releases | No |

### Reporting

Please do not open a public issue for a vulnerability.
Report it privately in one of these ways:

- a [GitHub security advisory](https://github.com/codeaiforge/agent-hardening-lab/security/advisories/new); or
- email to [dsofianos@codeaiforge.com](mailto:dsofianos@codeaiforge.com) with the subject `SECURITY: agent-hardening-lab`.

Include the affected profile and component, steps to reproduce and the impact you expect.

### Response targets

| Stage | Target |
|---|---|
| Acknowledgement | Within 3 working days |
| Initial assessment | Within 10 working days |

We will keep you informed and credit you in the release notes if you wish.
A confirmed bypass of a `hardened` control is published in `RESULTS.md` and the threat model, not hidden.

## Safe harbour

We will not pursue legal action against anyone who researches this repository in good faith, follows this policy, avoids harm to others and gives us reasonable time to fix an issue before disclosing it.
This safe harbour covers this repository only.
