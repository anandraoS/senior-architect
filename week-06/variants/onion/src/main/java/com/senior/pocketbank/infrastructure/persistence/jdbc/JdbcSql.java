package com.senior.pocketbank.infrastructure.persistence.jdbc;

/**
 * Infrastructure (JDBC adapter): every SQL statement of the adapter in one place (named parameters, no concatenation of
 * client values). Tables live in the schema chosen by the JDBC URL parameter {@code currentSchema}, so no statement names a
 * schema. Account ids are sorted {@code COLLATE "C"} so SQL order equals Java's {@code String.compareTo} for the ASCII ids
 * the pattern allows: the lock order and the memory adapter's order agree.
 */
final class JdbcSql {

    private JdbcSql() {
    }

    // ---- accounts -----------------------------------------------------------------------------------------------

    static final String ACCOUNTS_ALL = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             ORDER BY id COLLATE "C"
            """;

    static final String ACCOUNT_BY_ID = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id = :id
            """;

    /** Both rows in one ordered statement: the rows are locked in ascending id order (no deadlock between opposite transfers). */
    static final String ACCOUNTS_LOCK_ORDERED = """
            SELECT id, holder, balance_minor, opening_minor
              FROM accounts
             WHERE id IN (:first, :second)
             ORDER BY id COLLATE "C"
               FOR UPDATE
            """;

    static final String ACCOUNT_SET_BALANCE = "UPDATE accounts SET balance_minor = :balance WHERE id = :id";

    // ---- transfers ----------------------------------------------------------------------------------------------

    private static final String TRANSFER_COLUMNS = """
            id, idempotency_key, request_hash, from_account, to_account, amount_minor,
                   from_balance_minor, to_balance_minor, created_at""";

    static final String TRANSFER_BY_KEY = "SELECT " + TRANSFER_COLUMNS + " FROM transfers WHERE idempotency_key = :key";

    static final String TRANSFER_BY_ID = "SELECT " + TRANSFER_COLUMNS + " FROM transfers WHERE id = :id";

    static final String TRANSFER_NEXT_SEQUENCE = "SELECT nextval('transfer_seq')";

    static final String TRANSFER_INSERT = """
            INSERT INTO transfers (id, idempotency_key, request_hash, from_account, to_account, amount_minor,
                                   from_balance_minor, to_balance_minor, created_at)
            VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, :toBalance, :createdAt)
            """;

    static final String TRANSFER_COUNT = "SELECT count(*) FROM transfers";

    // ---- ledger -------------------------------------------------------------------------------------------------

    static final String LEDGER_INSERT = """
            INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor)
            VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)
            """;

    static final String LEDGER_BY_ACCOUNT = """
            SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor
              FROM ledger_entries
             WHERE account_id = :accountId
             ORDER BY id
            """;

    static final String LEDGER_COUNT = "SELECT count(*) FROM ledger_entries";

    // ---- fixture ------------------------------------------------------------------------------------------------

    static final String LEDGER_DELETE_ALL = "DELETE FROM ledger_entries";

    static final String TRANSFERS_DELETE_ALL = "DELETE FROM transfers";

    static final String ACCOUNT_UPSERT = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :opening)
            ON CONFLICT (id) DO UPDATE
               SET holder = EXCLUDED.holder, balance_minor = EXCLUDED.balance_minor,
                   opening_minor = EXCLUDED.opening_minor
            """;

    static final String ACCOUNT_SEED_IF_ABSENT = """
            INSERT INTO accounts (id, holder, balance_minor, opening_minor)
            VALUES (:id, :holder, :balance, :opening)
            ON CONFLICT (id) DO NOTHING
            """;

    /** Restarts the sequence so that the next {@code nextval} returns 1. */
    static final String SEQUENCE_RESTART = "SELECT setval('transfer_seq', 1, false)";
}
