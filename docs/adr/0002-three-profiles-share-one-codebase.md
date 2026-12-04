<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0002: The three profiles share one codebase and one system prompt

- **Status**: Accepted
- **Date**: 2026-12-04
- **Deciders**: Dimitris Sofianos (owner, through the scaffold specification)
- **Trace**: scaffold spec §1 principle 2, §6, §16 constraint 2

## Context

The lab compares `vulnerable`, `prompt-filter` and `hardened`.
If the profiles were separate applications, a difference in results could come from any difference in code, not from the controls.
If the hardened profile had a better system prompt, part of its effect would be wording.

## Decision

We will build one codebase per service and select behaviour with a Spring profile (`vulnerable`, `prompt-filter`, `hardened`).
Each control is a bean or a configuration switch that only its profile activates.
The `hardened` system prompt is the same resource file as the `vulnerable` one; a test fails if they differ.
`prompt-filter` adds only prompt-level defences: a hardened system prompt, spotlighting of untrusted content, and an input classifier.

## Options Considered

- **Option A — one codebase, profile switches** (chosen): the diff between profiles is the set of controls, and nothing else.
- **Option B — a branch or module per profile**: easier to read each one alone, but the comparison stops being fair as soon as they drift.

## Consequences

- A reader can list every control by searching for the profile name.
- Code paths for all three profiles ship in every image; the `vulnerable` paths need the loopback guard (scaffold spec §16 constraint 6).
- A test pins the identical system prompt, so a well-meant prompt fix cannot silently change the experiment.
