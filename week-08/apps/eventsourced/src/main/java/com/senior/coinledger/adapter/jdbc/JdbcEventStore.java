package com.senior.coinledger.adapter.jdbc;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link EventStore} port: the append-only {@code events} table.
 *
 * <p>Append is ONE transaction: it first takes {@code pg_advisory_xact_lock(8008)} (appenders run one at a time, so the
 * order of commits equals the order of positions; otherwise a projector that polls {@code position > checkpoint} could
 * skip an event whose transaction commits late), then looks up the command id (Duplicate), compares the current version
 * (Conflict), takes the next position from {@code event_position_seq} and inserts. The unique constraints
 * {@code (member_id, version)} and {@code (member_id, command_id)} stay the authoritative guards even if the lock were
 * removed: a unique violation is translated AFTER the transaction has rolled back (a PostgreSQL transaction that hit an
 * error is aborted and cannot be queried), by a fresh read that decides Duplicate or Conflict.
 *
 * <p>Constructor shape (documented for the wiring in {@code config}): {@code new JdbcEventStore(JdbcClient jdbc,
 * TransactionTemplate transactions, Clock clock)}. The {@code TransactionTemplate} must be built over a
 * {@code DataSourceTransactionManager} of the SAME {@code DataSource} the {@code JdbcClient} uses, otherwise the lock
 * and the insert would not share a transaction.
 */
public final class JdbcEventStore implements EventStore {

    private static final String COLUMNS =
            "position, event_id, member_id, version, schema_version, type, payload, command_id, recorded_at";

    private static final RowMapper<StoredEvent> MAPPER = (rs, rowNum) -> new StoredEvent(
            rs.getLong("position"),
            rs.getString("event_id"),
            rs.getString("member_id"),
            rs.getInt("version"),
            rs.getInt("schema_version"),
            rs.getString("type"),
            rs.getString("payload"),
            rs.getString("command_id"),
            rs.getString("recorded_at"));

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final Clock clock;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     * @param transactions the transaction template over the same data source
     * @param clock the clock that stamps {@code recordedAt}
     */
    public JdbcEventStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(event, "event");
        try {
            AppendOutcome outcome = transactions.execute(status -> appendInTransaction(memberId, expectedVersion, event));
            if (outcome == null) {
                throw new StoreException("event append produced no outcome");
            }
            return outcome;
        } catch (DuplicateKeyException violation) {
            // The transaction has rolled back and is gone: it is safe (and necessary) to read again, outside of it.
            return resolveViolation(memberId, expectedVersion, event);
        } catch (DataAccessException | TransactionException e) {
            throw JdbcSupport.failure("event append", e);
        }
    }

    private AppendOutcome appendInTransaction(String memberId, int expectedVersion, NewEvent event) {
        jdbc.sql("SELECT pg_advisory_xact_lock(8008)").query(JdbcSupport.ROW_NUMBER).list();
        Optional<StoredEvent> existing = selectByCommand(memberId, event.commandId());
        if (existing.isPresent()) {
            return new AppendOutcome.Duplicate(existing.get());
        }
        int actual = selectCurrentVersion(memberId);
        if (actual != expectedVersion) {
            return new AppendOutcome.Conflict(actual);
        }
        Long position = jdbc.sql("SELECT nextval('event_position_seq')").query(Long.class).single();
        StoredEvent stored = new StoredEvent(position, eventId(position), memberId, actual + 1, event.schemaVersion(),
                event.type(), event.payload(), event.commandId(), now());
        jdbc.sql("INSERT INTO events (" + COLUMNS + ") VALUES (:position, :eventId, :memberId, :version, :schemaVersion, "
                        + ":type, :payload, :commandId, :recordedAt)")
                .param("position", stored.position())
                .param("eventId", stored.eventId())
                .param("memberId", stored.memberId())
                .param("version", stored.version())
                .param("schemaVersion", stored.schemaVersion())
                .param("type", stored.type())
                .param("payload", stored.payload())
                .param("commandId", stored.commandId())
                .param("recordedAt", stored.recordedAt())
                .update();
        return new AppendOutcome.Appended(stored);
    }

    /** Decides Duplicate or Conflict after a unique violation, with fresh reads and no open transaction. */
    private AppendOutcome resolveViolation(String memberId, int expectedVersion, NewEvent event) {
        Optional<StoredEvent> existing = findByCommand(memberId, event.commandId());
        if (existing.isPresent()) {
            return new AppendOutcome.Duplicate(existing.get());
        }
        int actual = currentVersion(memberId);
        if (actual != expectedVersion) {
            return new AppendOutcome.Conflict(actual);
        }
        throw new StoreException(
                "event append refused by a unique constraint that no read can explain");
    }

    @Override
    public Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        return JdbcSupport.guard("find by command", () -> selectByCommand(memberId, commandId));
    }

    @Override
    public List<StoredEvent> loadStream(String memberId, int afterVersion) {
        return JdbcSupport.guard("load stream", () -> jdbc.sql("SELECT " + COLUMNS
                        + " FROM events WHERE member_id = :memberId AND version > :afterVersion ORDER BY version")
                .param("memberId", memberId)
                .param("afterVersion", afterVersion)
                .query(MAPPER)
                .list());
    }

    @Override
    public int currentVersion(String memberId) {
        return JdbcSupport.guard("current version", () -> selectCurrentVersion(memberId));
    }

    @Override
    public List<StoredEvent> readAfter(long position, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return JdbcSupport.guard("read after", () -> jdbc.sql("SELECT " + COLUMNS
                        + " FROM events WHERE position > :position ORDER BY position LIMIT :limit")
                .param("position", position)
                .param("limit", limit)
                .query(MAPPER)
                .list());
    }

    @Override
    public long headPosition() {
        return JdbcSupport.guard("head position", () -> {
            Long head = jdbc.sql("SELECT COALESCE(MAX(position), 0) FROM events").query(Long.class).single();
            return head;
        });
    }

    @Override
    public Optional<StoredEvent> findByEventId(String eventId) {
        return JdbcSupport.guard("find by event id", () -> jdbc.sql("SELECT " + COLUMNS
                        + " FROM events WHERE event_id = :eventId")
                .param("eventId", eventId)
                .query(MAPPER)
                .optional());
    }

    @Override
    public List<String> memberIds() {
        List<String> ids = new ArrayList<>(JdbcSupport.guard("member ids",
                () -> jdbc.sql("SELECT DISTINCT member_id FROM events").query(String.class).list()));
        ids.sort(JdbcEventStore::compareMembers);
        return List.copyOf(ids);
    }

    @Override
    public List<StoredEvent> recent(String memberOrNull, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        List<StoredEvent> newestFirst;
        if (memberOrNull == null) {
            newestFirst = JdbcSupport.guard("recent events", () -> jdbc.sql("SELECT " + COLUMNS
                            + " FROM events ORDER BY position DESC LIMIT :limit")
                    .param("limit", limit)
                    .query(MAPPER)
                    .list());
        } else {
            newestFirst = JdbcSupport.guard("recent events", () -> jdbc.sql("SELECT " + COLUMNS
                            + " FROM events WHERE member_id = :memberId ORDER BY position DESC LIMIT :limit")
                    .param("memberId", memberOrNull)
                    .param("limit", limit)
                    .query(MAPPER)
                    .list());
        }
        List<StoredEvent> oldestFirst = new ArrayList<>(newestFirst);
        Collections.reverse(oldestFirst);
        return List.copyOf(oldestFirst);
    }

    /**
     * Empties EVERY table of the schema and restarts the position sequence at 1, in one transaction that also takes the
     * append lock so that no appender interleaves.
     */
    @Override
    public void reset() {
        JdbcSupport.guard("reset", () -> transactions.execute(status -> {
            jdbc.sql("SELECT pg_advisory_xact_lock(8008)").query(JdbcSupport.ROW_NUMBER).list();
            // Lock order: history_view BEFORE wallet_view, the order in which JdbcReadModelStore.append touches them, so a
            // projector transaction that is still running cannot deadlock with this statement (TRUNCATE locks in list order).
            jdbc.sql("TRUNCATE TABLE events, snapshots, history_view, wallet_view, projector_checkpoint").update();
            // setval(..., false): the NEXT nextval returns 1. Needs no ownership of the sequence.
            jdbc.sql("SELECT setval('event_position_seq', 1, false)").query(Long.class).single();
            return Boolean.TRUE;
        }));
    }

    private Optional<StoredEvent> selectByCommand(String memberId, String commandId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM events WHERE member_id = :memberId AND command_id = :commandId")
                .param("memberId", memberId)
                .param("commandId", commandId)
                .query(MAPPER)
                .optional();
    }

    private int selectCurrentVersion(String memberId) {
        Integer version = jdbc.sql("SELECT COALESCE(MAX(version), 0) FROM events WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(Integer.class)
                .single();
        return version;
    }

    private String now() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    private static String eventId(long position) {
        // Locale.ROOT: the default locale could print non-ASCII digits.
        return String.format(Locale.ROOT, "EV-%06d", position);
    }

    /** Sorts member ids by their numeric part first, then as text; ids without a numeric part sort last. */
    private static int compareMembers(String a, String b) {
        int byNumber = Long.compare(numericPart(a), numericPart(b));
        return byNumber != 0 ? byNumber : a.compareTo(b);
    }

    private static long numericPart(String memberId) {
        if (memberId.length() > 1 && memberId.charAt(0) == 'M') {
            try {
                return Long.parseLong(memberId.substring(1));
            } catch (NumberFormatException e) {
                return Long.MAX_VALUE;
            }
        }
        return Long.MAX_VALUE;
    }
}
