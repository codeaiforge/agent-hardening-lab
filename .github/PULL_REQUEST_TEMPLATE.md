<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

## Summary

<!-- What does this change, and why? Link the issue it resolves. -->

## Type of change

- [ ] Attack or oracle
- [ ] Hardening control
- [ ] Service or infrastructure
- [ ] Documentation
- [ ] Other

## Results impact

- [ ] None
- [ ] PATCH: no change to any oracle or payload
- [ ] MINOR: a new attack, model or stack
- [ ] MAJOR: an oracle's success condition or a payload's meaning changes

## Checklist

- [ ] Commits follow Conventional Commits and are signed off (`git commit -s`).
- [ ] `reuse lint` and `./mvnw -B verify` pass.
- [ ] An ADR records any architectural decision.
- [ ] `CHANGELOG.md` is updated under `[Unreleased]`.
- [ ] `RESULTS.md` is unchanged, or changed only by the harness with matching raw results.
- [ ] Exploits target only lab services; all data is synthetic; no secrets.
