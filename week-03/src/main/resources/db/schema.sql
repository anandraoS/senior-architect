-- PocketBank schema. GENERATED / NOT EXECUTED. Executed at every start by spring.sql.init.mode=always, so every statement is idempotent.
-- The target schema is chosen by the JDBC URL (currentSchema=pocketbank, or pocketbank_test for the tests); the schemas and the
-- pocketbank_app role are created by db/init/10-roles-and-schemas.sh when the Compose database is first initialised.
-- All money is simulated: bigint minor units (paise) of INR, never floating point.
--
-- Script-splitting note: Spring splits this file at the semicolon and does not understand dollar quoting, so the trigger
-- function body below is written as an ordinary single-quoted string (quotes doubled) instead of a dollar-quoted block.
-- Keep this file free of backslashes for the same reason.

-- Accounts hold the balance PROJECTION; the ledger is the source of truth (INV-LEDGER checks the two agree).
CREATE TABLE IF NOT EXISTS accounts (
    id            text        PRIMARY KEY CHECK (id ~ '^[A-Za-z0-9-]{1,32}$'),
    holder        text        NOT NULL,
    currency      text        NOT NULL DEFAULT 'INR' CHECK (currency = 'INR'),
    balance_minor bigint      NOT NULL CHECK (balance_minor >= 0),
    opening_minor bigint      NOT NULL CHECK (opening_minor >= 0),
    version       bigint      NOT NULL DEFAULT 0,
    updated_at    timestamptz NOT NULL
);

-- The unique constraint is named explicitly: the engine recognises an idempotency race by this exact name (INV-ONCE).
CREATE TABLE IF NOT EXISTS transfers (
    id              uuid        PRIMARY KEY,
    idempotency_key text        NOT NULL,
    from_account    text        NOT NULL REFERENCES accounts (id),
    to_account      text        NOT NULL REFERENCES accounts (id),
    amount_minor    bigint      NOT NULL CHECK (amount_minor > 0),
    created_at      timestamptz NOT NULL,
    CONSTRAINT transfers_idempotency_key_key UNIQUE (idempotency_key),
    CHECK (from_account <> to_account)
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  bigserial   PRIMARY KEY,
    transfer_id         uuid        NOT NULL REFERENCES transfers (id),
    account_id          text        NOT NULL REFERENCES accounts (id),
    direction           text        NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor        bigint      NOT NULL CHECK (amount_minor > 0),
    balance_after_minor bigint      NOT NULL CHECK (balance_after_minor >= 0),
    created_at          timestamptz NOT NULL,
    UNIQUE (transfer_id, direction)
);

-- Statement history of one account, newest first (GET /accounts/{id}/ledger).
CREATE INDEX IF NOT EXISTS ledger_entries_account ON ledger_entries (account_id, id DESC);

-- INV-IMMUTABLE guard: ledger_entries and transfers are append-only for UPDATE and DELETE (SQLSTATE P0001).
-- TRUNCATE is NOT blocked by a row trigger: only the owner role can truncate, and only the fixture reset does. This is a guard,
-- not an audit-grade control (it cannot stop the superuser or the schema owner).
CREATE OR REPLACE FUNCTION pb_ledger_immutable() RETURNS trigger LANGUAGE plpgsql AS '
BEGIN
    RAISE EXCEPTION ''% is append-only'', TG_TABLE_NAME USING ERRCODE = ''P0001'';
END;
';

CREATE OR REPLACE TRIGGER ledger_entries_append_only
    BEFORE UPDATE OR DELETE ON ledger_entries
    FOR EACH ROW EXECUTE FUNCTION pb_ledger_immutable();

CREATE OR REPLACE TRIGGER transfers_append_only
    BEFORE UPDATE OR DELETE ON transfers
    FOR EACH ROW EXECUTE FUNCTION pb_ledger_immutable();

-- Lab only: used by the write-skew probe (/lab/isolation-probe). Deliberately NO per-row check: the rule "the sum must stay
-- >= 0" is enforced by the two competing transactions, which is exactly what write skew breaks.
CREATE TABLE IF NOT EXISTS lab_joint (
    id            text   PRIMARY KEY,
    balance_minor bigint NOT NULL
);
