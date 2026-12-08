-- PocketBank query-plan lab. GENERATED / NOT EXECUTED. Run by scripts/seed-plan-lab.sh as pocketbank_app (never run automatically).
-- LAB-ONLY FILE: it DROPs and re-creates its two tables so that it can be run again; it never touches the application tables.
-- Deterministic: no random(); every value is arithmetic on the generate_series value, so two runs build identical data.
--
-- Both tables hold 100000 rows spread over 1000 account ids (PL-0001 .. PL-1000, 100 rows each, interleaved by id).
-- plan_entries_noidx has no index (the planner can only Seq Scan); plan_entries_idx has the btree index below, which matches
-- the statement  SELECT ... WHERE account_id = :a ORDER BY id DESC LIMIT :limit.

DROP TABLE IF EXISTS plan_entries_noidx;
DROP TABLE IF EXISTS plan_entries_idx;

CREATE TABLE plan_entries_noidx (
    id           bigint,
    account_id   text,
    amount_minor bigint,
    created_at   timestamptz
);

CREATE TABLE plan_entries_idx (
    id           bigint,
    account_id   text,
    amount_minor bigint,
    created_at   timestamptz
);

INSERT INTO plan_entries_noidx (id, account_id, amount_minor, created_at)
SELECT g,
       'PL-' || lpad((((g - 1) % 1000) + 1)::text, 4, '0'),
       100 + (g % 9973),
       timestamptz '2025-01-01 00:00:00+00' + (g * interval '1 second')
  FROM generate_series(1, 100000) AS g;

INSERT INTO plan_entries_idx (id, account_id, amount_minor, created_at)
SELECT id, account_id, amount_minor, created_at FROM plan_entries_noidx;

CREATE INDEX plan_entries_idx_account ON plan_entries_idx (account_id, id DESC);

ANALYZE plan_entries_noidx;
ANALYZE plan_entries_idx;
