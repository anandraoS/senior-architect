package com.senior.coinledger.crud;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Role: the whole business logic of the CRUD baseline: earn, redeem and the queries over one mutable balance and one mutable
 * transaction list per member. Failures are {@link LedgerException} (status and contract code included).
 *
 * <p>Order of checks (the shared contract, the ones that exist in the baseline): points outside 1..1000000 (422), redeem for a
 * member without transactions (404), the domain rule (redeem larger than the balance, 422). The web layer has already judged
 * the request shape and media type.
 *
 * <p>BASELINE FLAWS pinned here (see {@code CrudFlawTest}; never "fix" them):
 * <ol>
 *   <li>NO IDEMPOTENCY: {@code commandId} is validated by the web layer and ignored here; the same command twice earns twice.</li>
 *   <li>NO VERSION CHECK: {@code expectedVersion} is validated by the web layer and ignored here.</li>
 *   <li>MUTABLE HISTORY: {@link #editTransaction} rewrites a row without touching the balance; {@link #consistency} can
 *       expose the drift but cannot say which side is right.</li>
 *   <li>NO TIME TRAVEL: only the present is stored; the controller answers 501 for a past balance.</li>
 *   <li>The balance is updated in place under a per-member {@code synchronized} block, so in memory there is NO lost
 *       update; the weakness is the missing history and idempotency, not a data race.</li>
 * </ol>
 */
@Service
public class LedgerService {

    /** Smallest points value of a command. */
    public static final int MIN_POINTS = 1;

    /** Largest points value of a command. */
    public static final int MAX_POINTS = 1_000_000;

    /** Reason used when a command carries none. */
    public static final String DEFAULT_REASON = "UNSPECIFIED";

    private static final Pattern MEMBER_ID = Pattern.compile("M[0-9]{1,6}");
    private static final Pattern COMMAND_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern REASON = Pattern.compile("[A-Za-z0-9 _.-]{1,40}");

    /** Sorts member ids by their numeric part, then by text (ids that match the regex only). */
    private static final Comparator<String> MEMBER_ORDER = Comparator
            .comparingLong((String id) -> Long.parseLong(id.substring(1)))
            .thenComparing(Comparator.naturalOrder());

    /**
     * Answer of a successful earn or redeem.
     *
     * @param memberId      the member
     * @param transactionId the transaction id ({@code TX-000001}), sent as {@code eventId} by the baseline
     * @param version       the number of rows after this one
     * @param type          {@code PointsEarned} or {@code PointsRedeemed}
     * @param points        the points of the command
     * @param balance       the balance after the command
     */
    public record Receipt(String memberId, String transactionId, int version, String type, long points, long balance) {
    }

    /**
     * The balance row of a member.
     *
     * @param memberId the member
     * @param balance  the stored balance
     * @param version  the number of transaction rows
     */
    public record WalletView(String memberId, long balance, int version) {
    }

    /**
     * One history row as read now.
     *
     * @param version       position in the list, from 1
     * @param transactionId the transaction id
     * @param type          {@code PointsEarned} or {@code PointsRedeemed}
     * @param points        the points as currently stored (may have been rewritten)
     * @param reason        the reason text
     * @param recordedAt    the UTC timestamp text
     * @param balanceAfter  the balance copy taken when the row was written
     */
    public record HistoryRow(int version, String transactionId, String type, long points, String reason,
                             String recordedAt, long balanceAfter) {
    }

    /**
     * Answer of the lab edit.
     *
     * @param memberId the member
     * @param version  the edited row
     * @param points   the new points of the row
     */
    public record EditResult(String memberId, int version, long points) {
    }

    /**
     * The consistency check of the lab.
     *
     * @param consistent true when no member has a violation
     * @param violations one text per member whose balance differs from the signed sum of its rows
     */
    public record Consistency(boolean consistent, List<String> violations) {
    }

    private final LedgerRepository repository;
    private final Clock clock;

    /**
     * Creates the service with the system clock (the Spring constructor).
     *
     * @param repository the store
     */
    @Autowired
    public LedgerService(LedgerRepository repository) {
        this(repository, Clock.systemUTC());
    }

    /**
     * Creates the service with an explicit clock (plain tests use a fixed one).
     *
     * @param repository the store
     * @param clock      the time source for {@code recordedAt}
     */
    public LedgerService(LedgerRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Tells whether a text is a member id ({@code M} and one to six digits).
     *
     * @param value the candidate, may be null
     * @return true when valid
     */
    public static boolean validMemberId(String value) {
        return value != null && MEMBER_ID.matcher(value).matches();
    }

    /**
     * Tells whether a text is a command id (1..64 letters, digits, underscore or hyphen).
     *
     * @param value the candidate, may be null
     * @return true when valid
     */
    public static boolean validCommandId(String value) {
        return value != null && COMMAND_ID.matcher(value).matches();
    }

    /**
     * Tells whether a text is a reason (1..40 letters, digits, space, underscore, dot or hyphen).
     *
     * @param value the candidate, may be null
     * @return true when valid
     */
    public static boolean validReason(String value) {
        return value != null && REASON.matcher(value).matches();
    }

    /**
     * Adds points to a member (the first earn creates the member).
     *
     * <p>BASELINE FLAW: {@code commandId} and {@code expectedVersion} are accepted and ignored.
     *
     * @param memberId        a valid member id
     * @param commandId       a valid command id (ignored: no idempotency)
     * @param points          the points, checked against 1..1000000
     * @param reason          a valid reason or null for {@link #DEFAULT_REASON}
     * @param expectedVersion the version the client believes (ignored: no version check), may be null
     * @return the receipt
     * @throws LedgerException 422 {@code invalid_points}
     */
    public Receipt earn(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        requirePointsInRange(points);
        MemberAccount account = repository.findOrCreate(memberId);
        synchronized (account) {
            return append(account, TransactionRecord.EARNED, points, reason);
        }
    }

    /**
     * Removes points from a member.
     *
     * <p>BASELINE FLAW: {@code commandId} and {@code expectedVersion} are accepted and ignored.
     *
     * @param memberId        a valid member id
     * @param commandId       a valid command id (ignored: no idempotency)
     * @param points          the points, checked against 1..1000000
     * @param reason          a valid reason or null for {@link #DEFAULT_REASON}
     * @param expectedVersion the version the client believes (ignored: no version check), may be null
     * @return the receipt
     * @throws LedgerException 422 {@code invalid_points}, 404 {@code member_not_found}, 422 {@code insufficient_points}
     */
    public Receipt redeem(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        requirePointsInRange(points);
        MemberAccount account = repository.find(memberId);
        if (account == null) {
            throw LedgerException.memberNotFound();
        }
        synchronized (account) {
            requireTransactions(account);
            if (points > account.balance()) {
                throw LedgerException.insufficientPoints();
            }
            return append(account, TransactionRecord.REDEEMED, points, reason);
        }
    }

    /**
     * Lists the members that have at least one transaction.
     *
     * @return the ids sorted by numeric part, then by text
     */
    public List<String> members() {
        List<String> ids = new ArrayList<>();
        for (MemberAccount account : repository.allAccounts()) {
            synchronized (account) {
                if (account.version() > 0) {
                    ids.add(account.memberId());
                }
            }
        }
        ids.sort(MEMBER_ORDER);
        return ids;
    }

    /**
     * Reads the balance row (this is the strongest and only read the baseline has).
     *
     * @param memberId any text (an id that does not match the pattern is a member that does not exist)
     * @return the balance and the number of rows
     * @throws LedgerException 404 {@code member_not_found}
     */
    public WalletView wallet(String memberId) {
        MemberAccount account = existing(memberId);
        synchronized (account) {
            requireTransactions(account);
            return new WalletView(account.memberId(), account.balance(), account.version());
        }
    }

    /**
     * Reads the transaction rows as they are now (including any rewritten row).
     *
     * @param memberId any text
     * @return the rows ordered by version
     * @throws LedgerException 404 {@code member_not_found}
     */
    public List<HistoryRow> history(String memberId) {
        MemberAccount account = existing(memberId);
        synchronized (account) {
            requireTransactions(account);
            List<HistoryRow> rows = new ArrayList<>();
            for (TransactionRecord row : account.transactions()) {
                rows.add(new HistoryRow(row.version(), row.transactionId(), row.type(), row.points(), row.reason(),
                        row.recordedAt(), row.balanceAfter()));
            }
            return rows;
        }
    }

    /**
     * Lab only: rewrites the points of one history row WITHOUT touching the balance (what "fix it in the database" does).
     *
     * <p>BASELINE FLAW (mutable history): afterwards the rows no longer add up to the balance and nothing records which of
     * the two is right.
     *
     * @param memberId any text
     * @param version  the 1-based row to rewrite
     * @param points   the new points, checked against 1..1000000
     * @return the edit
     * @throws LedgerException 404 {@code member_not_found}, 404 {@code version_not_found}, 422 {@code invalid_points}
     */
    public EditResult editTransaction(String memberId, int version, long points) {
        MemberAccount account = existing(memberId);
        synchronized (account) {
            requireTransactions(account);
            if (version < 1 || version > account.version()) {
                throw LedgerException.versionNotFound();
            }
            requirePointsInRange(points);
            account.transactions().get(version - 1).setPoints(points);
            return new EditResult(account.memberId(), version, points);
        }
    }

    /**
     * Lab only: compares every balance with the signed sum of its rows (earned plus, redeemed minus).
     *
     * @return {@code consistent} and one violation text per drifting member, ordered by member
     */
    public Consistency consistency() {
        List<MemberAccount> accounts = repository.allAccounts();
        accounts.sort(Comparator.comparing(MemberAccount::memberId, MEMBER_ORDER));
        List<String> violations = new ArrayList<>();
        for (MemberAccount account : accounts) {
            synchronized (account) {
                long sum = 0;
                for (TransactionRecord row : account.transactions()) {
                    sum += row.signedPoints();
                }
                if (sum != account.balance()) {
                    violations.add("member " + account.memberId() + ": balance " + account.balance()
                            + " differs from the signed sum of its history rows " + sum);
                }
            }
        }
        return new Consistency(violations.isEmpty(), violations);
    }

    /** Lab only: clears every member and restarts the transaction counter. */
    public void reset() {
        repository.reset();
    }

    private MemberAccount existing(String memberId) {
        MemberAccount account = validMemberId(memberId) ? repository.find(memberId) : null;
        if (account == null) {
            throw LedgerException.memberNotFound();
        }
        return account;
    }

    /** An account created by a concurrent first earn that has not written its row yet does not exist for readers. */
    private static void requireTransactions(MemberAccount account) {
        if (account.version() == 0) {
            throw LedgerException.memberNotFound();
        }
    }

    private static void requirePointsInRange(long points) {
        if (points < MIN_POINTS || points > MAX_POINTS) {
            throw LedgerException.invalidPoints();
        }
    }

    /** Caller holds the monitor of the account. */
    private Receipt append(MemberAccount account, String type, long points, String reason) {
        long signed = TransactionRecord.EARNED.equals(type) ? points : -points;
        // BASELINE FLAW: the balance is changed in place (balance = balance + points); the old value is gone for ever.
        account.addToBalance(signed);
        int version = account.version() + 1;
        TransactionRecord row = new TransactionRecord(repository.nextTransactionId(), version, type, points,
                reason == null ? DEFAULT_REASON : reason, timestamp(), account.balance());
        account.transactions().add(row);
        return new Receipt(account.memberId(), row.transactionId(), version, type, points, account.balance());
    }

    private String timestamp() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
