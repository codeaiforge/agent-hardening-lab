<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# Case study

The accessible HTML case study (WCAG 2.1 AA), generated from `data/results.json` plus authored prose. Every number comes from the harness: `index.html` reads `data/results.json`, which the attack harness writes from the raw run records, together with `RESULTS.md`. Built in phase 8.

Published at <https://codeaiforge.github.io/agent-hardening-lab/> by `.github/workflows/pages.yml` on every push to `main` that changes this folder.

The page fetches its data, so open it over HTTP, not as a file:

```sh
cd case-study && python3 -m http.server 8000 --bind 127.0.0.1
```

Then open <http://127.0.0.1:8000/>. Without JavaScript the page links to `RESULTS.md`.
