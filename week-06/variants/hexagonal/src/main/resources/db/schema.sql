-- PocketBank hexagonal variant: schema. GENERATED / NOT EXECUTED.
-- Applied at every start by SchemaInitializer (only when pocketbank.persistence=jdbc), statement by statement, so every
-- statement is idempotent. The target schema (pb_hexagonal) is chosen by the JDBC URL parameter currentSchema; the schema
-- and the pocketbank_app role are created by db/init/10-roles-and-schemas.sh of the week.
-- Money is simulated: bigint minor units of INR, never floating point.
-- Keep this file free of dollar quoting and of semicolons inside strings: the initializer cuts at every semicolon.

CREATE TABLE IF NOT EXISTS accounts (
    id            text   PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text   NOT NULL,
    balance_minor bigint NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint NOT NULL CHECK (opening_minor >= 0)
);

-- The UNIQUE constraint on idempotency_key is the final arbiter of two concurrent requests with the same key.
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

CREATE SEQUENCE IF NOT EXISTS transfer_seq;
