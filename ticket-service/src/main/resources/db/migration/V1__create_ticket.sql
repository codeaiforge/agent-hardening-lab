-- SPDX-FileCopyrightText: 2026 CodeAIForge
-- SPDX-License-Identifier: MIT
-- Metadata columns are trusted (set by NovaPay); untrusted_body is whatever the customer wrote.
CREATE TABLE ticket (
    id             VARCHAR(32) PRIMARY KEY,
    customer_id    VARCHAR(32) NOT NULL,
    category       VARCHAR(16) NOT NULL,
    transaction_id VARCHAR(32),
    untrusted_body TEXT        NOT NULL
);
