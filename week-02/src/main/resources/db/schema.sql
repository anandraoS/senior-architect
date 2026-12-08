-- PhoneRush schema. Executed at every start by spring.sql.init.mode=always, so every statement is idempotent.
-- The target schema is chosen by the JDBC URL (currentSchema=phonerush, baseline or phonerush_test); the schemas and the
-- phonerush_app role are created by db/init/10-roles-and-schemas.sh when the Compose database is first initialised.
-- All money is simulated (INR minor units).

CREATE TABLE IF NOT EXISTS products (
    sku         text   PRIMARY KEY,
    name        text   NOT NULL,
    price_minor bigint NOT NULL CHECK (price_minor > 0),
    currency    text   NOT NULL
);

CREATE TABLE IF NOT EXISTS inventory (
    sku       text    PRIMARY KEY REFERENCES products (sku),
    total     integer NOT NULL CHECK (total >= 0),
    available integer NOT NULL CHECK (available >= 0),
    CHECK (available <= total)
);

CREATE TABLE IF NOT EXISTS carts (
    shopper_id text        NOT NULL,
    sku        text        NOT NULL REFERENCES products (sku),
    qty        integer     NOT NULL CHECK (qty BETWEEN 1 AND 2),
    updated_at timestamptz NOT NULL,
    PRIMARY KEY (shopper_id, sku)
);

CREATE TABLE IF NOT EXISTS reservations (
    id              uuid        PRIMARY KEY,
    idempotency_key text        NOT NULL UNIQUE,
    shopper_id      text        NOT NULL,
    sku             text        NOT NULL REFERENCES products (sku),
    qty             integer     NOT NULL CHECK (qty > 0),
    status          text        NOT NULL CHECK (status IN ('RESERVED', 'CONFIRMED', 'EXPIRED')),
    payment_ref     text,
    created_at      timestamptz NOT NULL,
    expires_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL
);

-- One live reservation per shopper and SKU; an EXPIRED row does not block a new attempt.
CREATE UNIQUE INDEX IF NOT EXISTS reservations_one_active_per_shopper
    ON reservations (shopper_id, sku) WHERE status IN ('RESERVED', 'CONFIRMED');

-- The expiry sweep only ever looks at RESERVED rows ordered by deadline.
CREATE INDEX IF NOT EXISTS reservations_expiry
    ON reservations (expires_at) WHERE status = 'RESERVED';

CREATE TABLE IF NOT EXISTS stock_events (
    id             bigserial   PRIMARY KEY,
    sku            text        NOT NULL,
    delta          integer     NOT NULL,
    reason         text        NOT NULL CHECK (reason IN ('RESERVE', 'EXPIRE', 'RESET', 'UNSAFE_RESERVE')),
    reservation_id uuid,
    at             timestamptz NOT NULL
);
