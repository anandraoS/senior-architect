package com.senior.pocketbank.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;

import com.senior.pocketbank.application.AccountApplicationService;
import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.FaultSwitch;
import com.senior.pocketbank.application.LabApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Test support (NOT a test; no Spring): hand-written in-memory fakes of every repository interface of the domain ring plus
 * a recording unit of work and fault point, and the services wired over them. Plain tests of the inner rings use it, which
 * is the testability claim of the onion variant: no container, no database, no mocking library.
 *
 * <p>The fake unit of work restores a snapshot when the work throws, like a real transaction, and counts what happened so
 * tests can prove that the application service opened exactly one unit of work and let the failure leave it.
 */
public final class FakeWorld {

    private TreeMap<String, Account> accountMap = new TreeMap<>();
    private LinkedHashMap<String, Transfer> transferMap = new LinkedHashMap<>();
    private ArrayList<LedgerEntry> ledgerList = new ArrayList<>();
    private long sequence;

    private Transfer raceWinner;
    private boolean raceFired;
    private Runnable duringNextLock;

    /** Number of read-write units of work entered. */
    public int begun;
    /** Number of read-write units of work that completed normally. */
    public int committed;
    /** Number of read-write units of work that ended with an exception (state restored). */
    public int rolledBack;
    /** Number of read-only units of work entered. */
    public int readOnlyCalls;

    /** The account repository fake. */
    public final AccountRepository accounts = new FakeAccounts();
    /** The transfer repository fake. */
    public final TransferRepository transfers = new FakeTransfers();
    /** The ledger repository fake. */
    public final LedgerRepository ledger = new FakeLedger();
    /** The fixture repository fake. */
    public final FixtureRepository fixture = new FakeFixture();
    /** The unit of work fake. */
    public final UnitOfWork unitOfWork = new FakeUnit();
    /** The recording fault point that is also the lab switch. */
    public final FakeFault fault = new FakeFault();

    /** The transfer rules (real, pure Java). */
    public final TransferDomainService domain = new TransferDomainService();

    /** A fixed clock: 2026-01-02T03:04:05Z. */
    public final Clock clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC);

    private FakeWorld() {
        reset();
    }

    /** A world holding the two demo accounts and nothing else. */
    public static FakeWorld seeded() {
        return new FakeWorld();
    }

    /** The transfer service wired over the fakes. */
    public TransferApplicationService transferService() {
        return new TransferApplicationService(domain, unitOfWork, accounts, transfers, ledger, fault, clock);
    }

    /** The account service wired over the fakes. */
    public AccountApplicationService accountService() {
        return new AccountApplicationService(unitOfWork, accounts, ledger);
    }

    /** The audit service wired over the fakes. */
    public AuditApplicationService auditService() {
        return new AuditApplicationService(unitOfWork, accounts, transfers, ledger);
    }

    /** The lab service wired over the fakes (persistence reported as {@code memory}, lab on). */
    public LabApplicationService labService() {
        return new LabApplicationService(unitOfWork, fixture, fault, "memory", true);
    }

    // ---- inspection and tampering for tests ----------------------------------------------------------------------

    /** Balance of an account, failing the test with an exception when it is absent. */
    public long balanceOf(String id) {
        return accountMap.get(id).balanceMinor();
    }

    /** Number of stored transfers. */
    public int transferCount() {
        return transferMap.size();
    }

    /** A copy of the ledger in write order. */
    public List<LedgerEntry> ledgerEntries() {
        return List.copyOf(ledgerList);
    }

    /** Overwrites an account without going through any rule (to build a state the rules would never produce). */
    public void tamperAccount(Account account) {
        accountMap.put(account.id(), account);
    }

    /** Appends a ledger line without going through any rule. */
    public void tamperLedger(LedgerEntry entry) {
        ledgerList.add(entry);
    }

    /**
     * Simulates two concurrent requests with the same key: the next {@code save} of a transfer throws the duplicate-key
     * exception, and afterwards the given winner is "committed" and visible to lookups by its key.
     */
    public void raceOnNextSave(Transfer winner) {
        this.raceWinner = winner;
        this.raceFired = false;
    }

    /** Stores a transfer without going through any rule (a request that "committed" in another transaction). */
    public void tamperTransfer(Transfer transfer) {
        transferMap.put(transfer.id(), transfer);
    }

    /**
     * Simulates another request committing while this one waits for the account row locks: the action runs once, inside
     * the next {@code lockForTransfer}, before that call reads the rows (a locked read under read committed sees the
     * rows as the other transaction left them).
     */
    public void duringNextLock(Runnable action) {
        this.duringNextLock = action;
    }

    private void reset() {
        accountMap = new TreeMap<>();
        for (Account account : DemoAccounts.fixture()) {
            accountMap.put(account.id(), account);
        }
        transferMap = new LinkedHashMap<>();
        ledgerList = new ArrayList<>();
        sequence = 0;
    }

    // ---- fakes ---------------------------------------------------------------------------------------------------

    private final class FakeAccounts implements AccountRepository {
        @Override
        public List<Account> findAll() {
            return List.copyOf(accountMap.values());
        }

        @Override
        public Optional<Account> findById(String id) {
            return Optional.ofNullable(accountMap.get(id));
        }

        @Override
        public List<Account> lockForTransfer(String firstId, String secondId) {
            if (duringNextLock != null) {
                Runnable action = duringNextLock;
                duringNextLock = null;
                action.run();
            }
            String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
            String high = low.equals(firstId) ? secondId : firstId;
            List<Account> found = new ArrayList<>();
            if (accountMap.containsKey(low)) {
                found.add(accountMap.get(low));
            }
            if (accountMap.containsKey(high)) {
                found.add(accountMap.get(high));
            }
            return found;
        }

        @Override
        public void save(Account account) {
            accountMap.put(account.id(), account);
        }
    }

    private final class FakeTransfers implements TransferRepository {
        @Override
        public Optional<Transfer> findByIdempotencyKey(String key) {
            if (raceFired && raceWinner.idempotencyKey().equals(key)) {
                return Optional.of(raceWinner);
            }
            return transferMap.values().stream().filter(t -> t.idempotencyKey().equals(key)).findFirst();
        }

        @Override
        public Optional<Transfer> findById(String transferId) {
            return Optional.ofNullable(transferMap.get(transferId));
        }

        @Override
        public String nextTransferId() {
            return Transfer.idFor(++sequence);
        }

        @Override
        public void save(Transfer transfer) {
            if (raceWinner != null && !raceFired) {
                raceFired = true;
                throw new DuplicateIdempotencyKeyException();
            }
            transferMap.put(transfer.id(), transfer);
        }

        @Override
        public long count() {
            return transferMap.size();
        }
    }

    private final class FakeLedger implements LedgerRepository {
        @Override
        public void append(LedgerEntry entry) {
            ledgerList.add(entry);
        }

        @Override
        public List<LedgerEntry> findByAccount(String accountId) {
            return ledgerList.stream().filter(e -> e.accountId().equals(accountId)).toList();
        }

        @Override
        public long count() {
            return ledgerList.size();
        }
    }

    private final class FakeFixture implements FixtureRepository {
        @Override
        public int reset() {
            FakeWorld.this.reset();
            return DemoAccounts.fixture().size();
        }
    }

    private final class FakeUnit implements UnitOfWork {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            begun++;
            TreeMap<String, Account> accountsBefore = new TreeMap<>(accountMap);
            LinkedHashMap<String, Transfer> transfersBefore = new LinkedHashMap<>(transferMap);
            ArrayList<LedgerEntry> ledgerBefore = new ArrayList<>(ledgerList);
            long sequenceBefore = sequence;
            try {
                T result = work.get();
                committed++;
                return result;
            } catch (RuntimeException failure) {
                accountMap = accountsBefore;
                transferMap = transfersBefore;
                ledgerList = ledgerBefore;
                sequence = sequenceBefore;
                rolledBack++;
                throw failure;
            }
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            readOnlyCalls++;
            return work.get();
        }
    }

    /** Recording fault point and lab switch in one (like the real lab bean, but it throws a plain IllegalStateException). */
    public static final class FakeFault implements FaultPoint, FaultSwitch {
        private FailurePoint armed = FailurePoint.NONE;
        private final List<FailurePoint> reached = new ArrayList<>();

        @Override
        public void reach(FailurePoint point) {
            reached.add(point);
            if (armed != FailurePoint.NONE && armed == point) {
                throw new IllegalStateException("test failure at " + point);
            }
        }

        @Override
        public FailurePoint current() {
            return armed;
        }

        @Override
        public void arm(FailurePoint point) {
            this.armed = point;
        }

        /** The points reached so far, in order. */
        public List<FailurePoint> reached() {
            return List.copyOf(reached);
        }
    }
}
