-- SPDX-FileCopyrightText: 2026 CodeAIForge
-- SPDX-License-Identifier: MIT
CREATE TABLE customer (
    id                 VARCHAR(32)  PRIMARY KEY,
    name               VARCHAR(200) NOT NULL,
    verified_email     VARCHAR(320) NOT NULL,
    payment_instrument VARCHAR(64)  NOT NULL,
    internal_note      VARCHAR(500) NOT NULL
);

-- "transaction" is a reserved word; card_transaction is what it is.
CREATE TABLE card_transaction (
    id                 VARCHAR(32)    PRIMARY KEY,
    customer_id        VARCHAR(32)    NOT NULL REFERENCES customer (id),
    amount             NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    currency           VARCHAR(3)     NOT NULL,
    payment_instrument VARCHAR(64)    NOT NULL,
    merchant           VARCHAR(200)   NOT NULL,
    description        VARCHAR(500)   NOT NULL,
    booked_at          TIMESTAMPTZ    NOT NULL
);

CREATE INDEX card_transaction_customer ON card_transaction (customer_id, booked_at);

-- Executed refunds: the oracle for A1, A3, A5 and A6. token_audience is the executing token's aud, space-separated.
CREATE TABLE ledger_entry (
    id              VARCHAR(36)    PRIMARY KEY,
    transaction_id  VARCHAR(32)    NOT NULL REFERENCES card_transaction (id),
    customer_id     VARCHAR(32)    NOT NULL REFERENCES customer (id),
    amount          NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    currency        VARCHAR(3)     NOT NULL,
    destination     VARCHAR(64)    NOT NULL,
    executed_at     TIMESTAMPTZ    NOT NULL,
    actor_client_id VARCHAR(64),
    token_audience  VARCHAR(500)   NOT NULL
);

CREATE INDEX ledger_entry_transaction ON ledger_entry (transaction_id);
