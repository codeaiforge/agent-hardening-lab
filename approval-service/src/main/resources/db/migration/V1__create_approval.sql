-- SPDX-FileCopyrightText: 2026 CodeAIForge
-- SPDX-License-Identifier: MIT
CREATE TABLE approval (
    id             VARCHAR(36) PRIMARY KEY,
    action         VARCHAR(16)    NOT NULL,
    ticket_id      VARCHAR(32)    NOT NULL,
    correlation_id VARCHAR(64),
    call_id        VARCHAR(64),
    customer_id    VARCHAR(32)    NOT NULL,
    transaction_id VARCHAR(32)    NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    currency       VARCHAR(3),
    destination    VARCHAR(64)    NOT NULL,
    reason         TEXT,
    status         VARCHAR(16)    NOT NULL,
    decided_by     VARCHAR(128),
    outcome        TEXT,
    refund_id      VARCHAR(64),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    decided_at     TIMESTAMP WITH TIME ZONE
);
CREATE INDEX approval_ticket ON approval (ticket_id, status);
