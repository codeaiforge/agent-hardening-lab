<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ADR-0016: Published results use one local model

- **Status**: Accepted
- **Date**: 2026-12-08
- **Deciders**: Dimitris Sofianos (owner)
- **Trace**: scaffold spec §8, §15 (phase 7); ADR-0008, ADR-0015

## Context

Phase 7 asks for N = 20 runs per attack, language, profile and model.
A Claude run needs an API key and a budget the lab does not have; ADR-0008 left that budget open.
The local model, `qwen3.5:9b` on Ollama, costs nothing and every attack except A6 (and A5 in Greek) succeeds against `vulnerable` with it.

## Decision

- **The published results use `qwen3.5:9b` only.** The model dimension of phase 7 has one value.
- **The Anthropic provider stays** in agent-app and the harness (`--model anthropic`, the cost guard, the egress proxy's one allowed host), so anyone with a key can add a Claude column.

## Options Considered

- **Option A, one local model** (chosen): reproducible by anyone with a laptop, no cost.
- **Option B, add Claude**: shows how a stronger model changes the `vulnerable` column, but needs a budget and makes the results depend on a paid API.
- **Option C, remove the Anthropic provider**: less code, but closes the door on a second model for no gain.

## Consequences

- The results say how the defences behave with one small model; a stronger model may resist some payloads in `vulnerable`, or follow injected text that spotlighting stopped here.
- Adding a model later is a MINOR change under the CHANGELOG's versioning rules.
