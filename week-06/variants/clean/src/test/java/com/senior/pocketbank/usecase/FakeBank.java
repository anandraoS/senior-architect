package com.senior.pocketbank.usecase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.TransferRecord;

/**
 * Test helper (hand-written fake, no mock library): a complete in-memory bank for the use-case tests. It implements the
 * four gateway ports and the {@link TransactionBoundary} over ONE state object, and its transaction boundary snapshots that
 * state and restores it when the work throws, so a fault-injecting {@link FaultPoint} can prove the rollback rule of the
 * interactor without any adapter, any Spring class or any database.
 *
 * <p>Written independently of the production memory adapter on purpose: the use-case tests must not depend on an adapter.
 */
public final class FakeBank {

    private static final class State {
        final TreeMap<String, Account> accounts = new TreeMap<>();
        final LinkedHashMap<String, TransferRecord> byId = new LinkedHashMap<>();
        final HashMap<String, TransferRecord> byKey = new HashMap<>();
        final ArrayList<LedgerEntry> ledger = new ArrayList<>();
        long sequence;

        State copy() {
            State copy = new State();
            copy.accounts.putAll(accounts);
            copy.byId.putAll(byId);
            copy.byKey.putAll(byKey);
            copy.ledger.addAll(ledger);
            copy.sequence = sequence;
            return copy;
        }
    }

    private State state = freshState();
    private boolean staleLookupOnce;
    private int unitsStarted;
    private int unitsRolledBack;

    private static State freshState() {
        State fresh = new State();
        for (Account account : Fixture.accounts()) {
            fresh.accounts.put(account.id(), account);
        }
        return fresh;
    }

    /** The account port over this bank. */
    public AccountGateway accounts() {
        return new AccountGateway() {
            @Override
            public List<Account> findAll() {
                return List.copyOf(state.accounts.values());
            }

            @Override
            public Optional<Account> findById(String id) {
                return Optional.ofNullable(state.accounts.get(id));
            }

            @Override
            public List<Account> lockForUpdate(String firstId, String secondId) {
                List<Account> found = new ArrayList<>();
                String low = firstId.compareTo(secondId) <= 0 ? firstId : secondId;
                String high = firstId.compareTo(secondId) <= 0 ? secondId : firstId;
                if (state.accounts.containsKey(low)) {
                    found.add(state.accounts.get(low));
                }
                if (!high.equals(low) && state.accounts.containsKey(high)) {
                    found.add(state.accounts.get(high));
                }
                return found;
            }

            @Override
            public void save(Account account) {
                state.accounts.put(account.id(), account);
            }
        };
    }

    /** The transfer port over this bank. */
    public TransferGateway transfers() {
        return new TransferGateway() {
            @Override
            public Optional<TransferRecord> findByIdempotencyKey(String key) {
                if (staleLookupOnce) {
                    staleLookupOnce = false;
                    return Optional.empty();
                }
                return Optional.ofNullable(state.byKey.get(key));
            }

            @Override
            public Optional<TransferRecord> findById(String id) {
                return Optional.ofNullable(state.byId.get(id));
            }

            @Override
            public String nextId() {
                state.sequence++;
                return String.format(Locale.ROOT, "TRF-%06d", state.sequence);
            }

            @Override
            public void insert(TransferRecord transfer) {
                if (state.byKey.containsKey(transfer.idempotencyKey())) {
                    throw new DuplicateIdempotencyKeyException(new IllegalStateException("fake unique violation"));
                }
                state.byId.put(transfer.id(), transfer);
                state.byKey.put(transfer.idempotencyKey(), transfer);
            }

            @Override
            public long countTransfers() {
                return state.byId.size();
            }
        };
    }

    /** The ledger port over this bank. */
    public LedgerGateway ledger() {
        return new LedgerGateway() {
            @Override
            public void append(LedgerEntry entry) {
                state.ledger.add(entry);
            }

            @Override
            public List<LedgerEntry> findByAccount(String accountId) {
                return state.ledger.stream().filter(entry -> entry.accountId().equals(accountId)).toList();
            }

            @Override
            public long countEntries() {
                return state.ledger.size();
            }
        };
    }

    /** The transaction port: snapshot, run, restore on any RuntimeException, rethrow. */
    public TransactionBoundary transactions() {
        return new TransactionBoundary() {
            @Override
            public <T> T execute(Supplier<T> work) {
                unitsStarted++;
                State snapshot = state.copy();
                try {
                    return work.get();
                } catch (RuntimeException e) {
                    state = snapshot;
                    unitsRolledBack++;
                    throw e;
                }
            }
        };
    }

    /** The next idempotency lookup answers "unknown" although the key is stored (a concurrent request committed meanwhile). */
    public void staleIdempotencyLookupOnce() {
        staleLookupOnce = true;
    }

    /** Overwrites a balance without a ledger line, to build a corrupted bank for the audit test. */
    public void tamperBalance(String accountId, long balanceMinor) {
        Account old = state.accounts.get(accountId);
        state.accounts.put(accountId, new Account(old.id(), old.holder(), balanceMinor, old.openingMinor()));
    }

    /** Current balance of an account. */
    public long balanceOf(String accountId) {
        return state.accounts.get(accountId).balanceMinor();
    }

    /** Number of stored transfers. */
    public int transferCount() {
        return state.byId.size();
    }

    /** Number of stored ledger lines. */
    public int ledgerCount() {
        return state.ledger.size();
    }

    /** How many units of work were started. */
    public int unitsStarted() {
        return unitsStarted;
    }

    /** How many units of work were rolled back. */
    public int unitsRolledBack() {
        return unitsRolledBack;
    }
}
