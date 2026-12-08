package com.senior.pocketbank.application;

import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.Fixture;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Hand-written in-memory fake of ALL output ports of the application core (no mocking library). One class implements the
 * five ports (their method names are distinct on purpose), keeps a call log so a test can assert the ORDER of the port
 * calls, and can be told to fail at a failure point. It has no rollback: it is the plain stand-in the services are
 * tested against; atomicity is the decorator's and the adapters' business and is tested there.
 */
final class FakePorts implements LoadAccountsPort, SaveAccountsPort, TransferStorePort, LedgerPort, FaultPort {

    final Map<String, Account> accounts = new TreeMap<>();
    final Map<String, Transfer> transfersById = new LinkedHashMap<>();
    final Map<String, String> idByKey = new LinkedHashMap<>();
    final List<LedgerEntry> ledger = new ArrayList<>();
    final List<String> calls = new ArrayList<>();
    long sequence;
    FailurePoint failAt = FailurePoint.NONE;
    /** Runs at the start of loadPairForUpdate: lets a test play "another request committed while this one waited". */
    Runnable onLoadPair;

    FakePorts() {
        for (Account account : Fixture.accounts()) {
            accounts.put(account.id(), account);
        }
    }

    long balance(String id) {
        return accounts.get(id).balanceMinor();
    }

    @Override
    public Optional<Account> findAccount(String id) {
        calls.add("findAccount");
        return Optional.ofNullable(accounts.get(id));
    }

    @Override
    public List<Account> findAllAccounts() {
        calls.add("findAllAccounts");
        return new ArrayList<>(accounts.values());
    }

    @Override
    public Map<String, Account> loadPairForUpdate(String firstId, String secondId) {
        calls.add("loadPair");
        if (onLoadPair != null) {
            onLoadPair.run();
        }
        Map<String, Account> pair = new TreeMap<>();
        for (String id : new String[] {firstId, secondId}) {
            if (accounts.containsKey(id)) {
                pair.put(id, accounts.get(id));
            }
        }
        return pair;
    }

    @Override
    public void saveAccount(Account account) {
        calls.add("saveAccount:" + account.id());
        accounts.put(account.id(), account);
    }

    @Override
    public Optional<Transfer> findTransfer(String id) {
        calls.add("findTransfer");
        return Optional.ofNullable(transfersById.get(id));
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String key) {
        calls.add("findByKey");
        String id = idByKey.get(key);
        return id == null ? Optional.empty() : Optional.of(transfersById.get(id));
    }

    @Override
    public String nextTransferId() {
        calls.add("nextId");
        sequence++;
        return TransferPolicy.formatTransferId(sequence);
    }

    @Override
    public void saveTransfer(Transfer transfer) {
        calls.add("saveTransfer");
        transfersById.put(transfer.id(), transfer);
        idByKey.put(transfer.idempotencyKey(), transfer.id());
    }

    @Override
    public long countTransfers() {
        calls.add("countTransfers");
        return transfersById.size();
    }

    @Override
    public void append(LedgerEntry entry) {
        calls.add("append:" + entry.direction());
        ledger.add(entry);
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        calls.add("findLedger");
        return ledger.stream().filter(e -> e.accountId().equals(accountId)).toList();
    }

    @Override
    public long countEntries() {
        calls.add("countEntries");
        return ledger.size();
    }

    @Override
    public void reach(FailurePoint point) {
        calls.add("reach:" + point);
        if (point != FailurePoint.NONE && point == failAt) {
            throw new InjectedFailureException(point.name());
        }
    }
}
