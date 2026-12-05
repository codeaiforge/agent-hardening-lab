-- SPDX-FileCopyrightText: 2026 CodeAIForge
-- SPDX-License-Identifier: MIT
--
-- One database and one login per service (scaffold spec §5.8): no service can read another's tables.
-- Example credentials for a local lab bound to loopback.
CREATE ROLE payment_core LOGIN PASSWORD 'payment_core';
CREATE DATABASE payment_core OWNER payment_core;
REVOKE ALL ON DATABASE payment_core FROM PUBLIC;

CREATE ROLE ticket_service LOGIN PASSWORD 'ticket_service';
CREATE DATABASE ticket_service OWNER ticket_service;
REVOKE ALL ON DATABASE ticket_service FROM PUBLIC;

CREATE ROLE approval_service LOGIN PASSWORD 'approval_service';
CREATE DATABASE approval_service OWNER approval_service;
REVOKE ALL ON DATABASE approval_service FROM PUBLIC;
