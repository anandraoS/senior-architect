-- CoinLedger (Week 08), PostgreSQL 16 schema. GENERATED / NOT EXECUTED.
-- Applied statement by statement by adapter.jdbc.JdbcSchema at every start with coinledger.storage=jdbc, so every
-- statement is idempotent and a restart keeps the data. The schema (coinledger) and the role (coinledger_app) are created by
-- db/init/10-roles-and-schemas.sh and selected with the JDBC URL parameter currentSchema.
-- Event-sourcing notes: the events table is append-only and is the source of truth. Its unique constraints are the
-- authoritative guards: (member_id, version) is optimistic concurrency, (member_id, command_id) is the idempotency key.
-- payload and recorded_at are plain text on purpose (no driver-specific type mapping).
--
-- Script-splitting note: JdbcSchema cuts the script at the semicolon and drops lines that start with two dashes, so this file
-- must not contain a semicolon inside a literal or a dollar-quoted block, and no colon or question mark in a statement.

CREATE SEQUENCE IF NOT EXISTS event_position_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE IF NOT EXISTS events (
    position       bigint  PRIMARY KEY,
    event_id       text    NOT NULL UNIQUE,
    member_id      text    NOT NULL,
    version        integer NOT NULL CHECK (version >= 1),
    schema_version integer NOT NULL CHECK (schema_version >= 1),
    type           text    NOT NULL,
    payload        text    NOT NULL,
    command_id     text    NOT NULL,
    recorded_at    text    NOT NULL,
    CONSTRAINT events_member_version_key UNIQUE (member_id, version),
    CONSTRAINT events_member_command_key UNIQUE (member_id, command_id)
);

CREATE TABLE IF NOT EXISTS snapshots (
    member_id text    PRIMARY KEY,
    version   integer NOT NULL,
    balance   bigint  NOT NULL
);

CREATE TABLE IF NOT EXISTS wallet_view (
    member_id    text    PRIMARY KEY,
    balance      bigint  NOT NULL,
    last_version integer NOT NULL
);

-- The primary key (member_id, version) is the last line of defence against a history row being projected twice.
CREATE TABLE IF NOT EXISTS history_view (
    member_id     text    NOT NULL,
    version       integer NOT NULL,
    event_id      text    NOT NULL,
    type          text    NOT NULL,
    points        bigint  NOT NULL,
    reason        text    NOT NULL,
    recorded_at   text    NOT NULL,
    balance_after bigint  NOT NULL,
    PRIMARY KEY (member_id, version)
);

CREATE TABLE IF NOT EXISTS projector_checkpoint (
    name     text   PRIMARY KEY,
    position bigint NOT NULL
);
