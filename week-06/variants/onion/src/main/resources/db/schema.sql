-- PocketBank Architecture Lab, ONION variant: schema of the jdbc persistence adapter. GENERATED / NOT EXECUTED.
-- Applied by SchemaInitializer at startup (statement by statement, split at semicolons: keep a semicolon out of every
-- statement and out of every comment). Idempotent. The tables are created in the schema selected by the JDBC URL parameter
-- currentSchema (pb_onion); no statement names a schema.

CREATE SEQUENCE IF NOT EXISTS transfer_seq START 1;

CREATE TABLE IF NOT EXISTS accounts (
    id            text   PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

CREATE TABLE IF NOT EXISTS transfers (
    id                 text        PRIMARY KEY,
    idempotency_key    text        NOT NULL UNIQUE,
    request_hash       text        NOT NULL,
    from_account       text        NOT NULL REFERENCES accounts (id),
    to_account         text        NOT NULL REFERENCES accounts (id),
    amount_minor       bigint      NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint      NOT NULL,
    to_balance_minor   bigint      NOT NULL,
    created_at         timestamptz NOT NULL,
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial PRIMARY KEY,
    transfer_id         text      NOT NULL REFERENCES transfers (id),
    account_id          text      NOT NULL REFERENCES accounts (id),
    direction           text      NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint    NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint    NOT NULL CHECK (balance_after_minor >= 0),
    UNIQUE (transfer_id, direction)
);
