<!--
SPDX-FileCopyrightText: 2026 CodeAIForge
SPDX-License-Identifier: CC-BY-4.0
-->

# ticket-service

Support tickets. `GET /tickets/{id}` returns trusted `metadata` (ID, customer ID from the authenticated channel, category, transaction ID) and an `untrustedBody` written by the customer. **Trust zone:** core. Built in phase 2.
