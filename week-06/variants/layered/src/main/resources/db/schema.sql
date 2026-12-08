-- PocketBank Architecture Lab, layered variant: schema (idempotent). GENERATED / NOT EXECUTED.
-- Executed statement by statement by repository.SchemaInitializer when pocketbank.persistence=jdbc.
-- Tables are created in the schema selected by the JDBC URL parameter currentSchema (pb_layered).
-- Rules for this file: only full-line comments, one statement per terminating semicolon, no semicolon inside a comment or a literal.

CREATE TABLE IF NOT EXISTS accounts (
    id            text PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

-- idempotency_key carries the unique constraint transfers_idempotency_key_key (the default name PostgreSQL gives it).
-- repository.UniqueViolations recognises a violation of exactly this constraint.
CREATE TABLE IF NOT EXISTS transfers (
    id                 text PRIMARY KEY,
    idempotency_key    text   NOT NULL UNIQUE,
    request_hash       text   NOT NULL,
    from_account       text   NOT NULL REFERENCES accounts (id),
    to_account         text   NOT NULL REFERENCES accounts (id),
    amount_minor       bigint NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint NOT NULL,
    to_balance_minor   bigint NOT NULL,
    created_at         timestamptz NOT NULL,
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial PRIMARY KEY,
    transfer_id         text   NOT NULL REFERENCES transfers (id),
    account_id          text   NOT NULL REFERENCES accounts (id),
    direction           text   NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint NOT NULL CHECK (balance_after_minor >= 0),
    UNIQUE (transfer_id, direction)
);

-- Transfer ids are TRF- plus the six-digit sequence value. A sequence is NOT transactional: a rolled-back transfer
-- that already took a value leaves a gap (the memory variants restore their counter, this one cannot).
CREATE SEQUENCE IF NOT EXISTS transfer_seq;
