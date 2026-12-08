-- PocketBank Architecture Lab, variant CLEAN: PostgreSQL schema. GENERATED / NOT EXECUTED.
-- Applied statement by statement by this variant's own SchemaInitializer at every start with pocketbank.persistence=jdbc,
-- so every statement is idempotent. The schema is chosen by the JDBC URL parameter currentSchema (pb_clean); the schema and
-- the pocketbank_app role are created by db/init/10-roles-and-schemas.sh.
-- All money is simulated: bigint minor units of INR, never floating point.
--
-- Script-splitting note: SchemaInitializer splits at the semicolon and drops lines that start with two dashes, so this file
-- must not contain a semicolon inside a string literal or a dollar-quoted block.

CREATE TABLE IF NOT EXISTS accounts (
    id            text   PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

-- The unique constraint is named: a violation of it is how two concurrent requests with one key are told apart from a bug.
CREATE TABLE IF NOT EXISTS transfers (
    id                 text        PRIMARY KEY,
    idempotency_key    text        NOT NULL,
    request_hash       text        NOT NULL,
    from_account       text        NOT NULL REFERENCES accounts (id),
    to_account         text        NOT NULL REFERENCES accounts (id),
    amount_minor       bigint      NOT NULL CHECK (amount_minor > 0),
    from_balance_minor bigint      NOT NULL,
    to_balance_minor   bigint      NOT NULL,
    created_at         timestamptz NOT NULL,
    CONSTRAINT transfers_idempotency_key_key UNIQUE (idempotency_key),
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

CREATE INDEX IF NOT EXISTS ledger_entries_account ON ledger_entries (account_id, id);

CREATE SEQUENCE IF NOT EXISTS transfer_seq;

-- Fixture: INR 1,000.00 each. Inserted only when missing, so a restart keeps the data.
INSERT INTO accounts (id, holder, balance_minor, opening_minor) VALUES ('ACC-A', 'Asha Rao', 100000, 100000) ON CONFLICT (id) DO NOTHING;

INSERT INTO accounts (id, holder, balance_minor, opening_minor) VALUES ('ACC-B', 'Bala Iyer', 100000, 100000) ON CONFLICT (id) DO NOTHING;
