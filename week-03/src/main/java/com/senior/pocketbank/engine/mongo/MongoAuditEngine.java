package com.senior.pocketbank.engine.mongo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.AccountRecon;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.port.AuditEngine;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Read side for the MongoDB variant (UNVERIFIED, never run). Plain reads take no locks. {@link #reconcile()} computes the same
 * checks and the same result shape as the SQL version, but in Java over the collections, because MongoDB has no cross-collection
 * constraint to lean on: INV-TOTAL (sum of balances equals sum of opening balances), INV-LEDGER (per account opening + credits
 * - debits equals the balance) and INV-PAIRED (every transfer has exactly one DEBIT and one CREDIT of its amount; a ledger
 * entry whose transfer does not exist also counts as unpaired). The reads run in one read-only snapshot transaction so that a
 * concurrent transfer cannot make a correct state look broken.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoAuditEngine implements AuditEngine {

    private static final Logger LOG = LoggerFactory.getLogger(MongoAuditEngine.class);

    private final MongoClient client;
    private final MongoCollection<Document> accounts;
    private final MongoCollection<Document> transfers;
    private final MongoCollection<Document> ledger;

    public MongoAuditEngine(MongoClient client, MongoDatabase database) {
        this.client = client;
        this.accounts = database.getCollection(MongoDocs.ACCOUNTS);
        this.transfers = database.getCollection(MongoDocs.TRANSFERS);
        this.ledger = database.getCollection(MongoDocs.LEDGER);
    }

    @Override
    public List<Account> accounts() {
        List<Document> docs = accounts.find().sort(Sorts.ascending("_id")).into(new ArrayList<>());
        List<Account> result = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            result.add(MongoDocs.toAccount(doc));
        }
        return result;
    }

    @Override
    public Optional<Account> account(String id) {
        Document doc = accounts.find(Filters.eq("_id", id)).first();
        return doc == null ? Optional.empty() : Optional.of(MongoDocs.toAccount(doc));
    }

    @Override
    public List<LedgerEntry> ledger(String accountId, int limit) {
        // The compound index (accountId, _id desc) serves this query without a sort stage.
        List<Document> docs = ledger.find(Filters.eq("accountId", accountId))
                .sort(Sorts.descending("_id"))
                .limit(limit)
                .into(new ArrayList<>());
        List<LedgerEntry> result = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            result.add(MongoDocs.toLedgerEntry(doc));
        }
        return result;
    }

    @Override
    public Reconciliation reconcile() {
        try (ClientSession session = client.startSession()) {
            boolean finished = false;
            try {
                session.startTransaction(TransactionOptions.builder().readConcern(ReadConcern.SNAPSHOT).build());
                Reconciliation result = reconcileIn(session);
                session.commitTransaction();
                finished = true;
                return result;
            } finally {
                if (!finished) {
                    abortQuietly(session);
                }
            }
        }
    }

    private Reconciliation reconcileIn(ClientSession session) {
        List<Document> accountDocs = accounts.find(session).sort(Sorts.ascending("_id")).into(new ArrayList<>());

        // Ledger pass: per-account credit/debit sums and per-transfer counts, streamed (no full copy in memory).
        Map<String, long[]> perAccount = new HashMap<>();   // [credits, debits]
        Map<String, long[]> perTransfer = new HashMap<>();  // [debitCount, creditCount, debitAmount, creditAmount]
        long ledgerEntries = 0;
        try (MongoCursor<Document> cursor = ledger.find(session)
                .projection(Projections.include("transferId", "accountId", "direction", "amountMinor"))
                .iterator()) {
            while (cursor.hasNext()) {
                Document entry = cursor.next();
                ledgerEntries++;
                boolean debit = "DEBIT".equals(entry.getString("direction"));
                long amount = MongoDocs.num(entry, "amountMinor");
                long[] sums = perAccount.computeIfAbsent(entry.getString("accountId"), k -> new long[2]);
                sums[debit ? 1 : 0] += amount;
                long[] pair = perTransfer.computeIfAbsent(entry.getString("transferId"), k -> new long[4]);
                pair[debit ? 0 : 1]++;
                pair[debit ? 2 : 3] += amount;
            }
        }

        // Transfer pass: INV-PAIRED. Entries are removed from the map as their transfer is matched; what is left over
        // belongs to a transfer that does not exist.
        long unpaired = 0;
        try (MongoCursor<Document> cursor = transfers.find(session)
                .projection(Projections.include("amountMinor"))
                .iterator()) {
            while (cursor.hasNext()) {
                Document transfer = cursor.next();
                long amount = MongoDocs.num(transfer, "amountMinor");
                long[] pair = perTransfer.remove(transfer.getString("_id"));
                boolean paired = pair != null && pair[0] == 1 && pair[1] == 1 && pair[2] == amount && pair[3] == amount;
                if (!paired) {
                    unpaired++;
                }
            }
        }
        unpaired += perTransfer.size();

        List<AccountRecon> recon = new ArrayList<>(accountDocs.size());
        long totalBalance = 0;
        long totalOpening = 0;
        boolean allAccountsOk = true;
        for (Document doc : accountDocs) {
            String id = doc.getString("_id");
            long balance = MongoDocs.num(doc, "balanceMinor");
            long opening = MongoDocs.num(doc, "openingMinor");
            long[] sums = perAccount.getOrDefault(id, new long[2]);
            long expected = opening + sums[0] - sums[1];
            boolean ok = expected == balance;
            allAccountsOk &= ok && balance >= 0; // balance >= 0 is INV-NONNEG
            totalBalance += balance;
            totalOpening += opening;
            recon.add(new AccountRecon(id, balance, opening, sums[0], sums[1], expected, ok));
        }
        boolean totalOk = totalBalance == totalOpening;
        return new Reconciliation(
                totalOk && unpaired == 0 && allAccountsOk, totalBalance, totalOpening, totalOk, ledgerEntries, unpaired, recon);
    }

    private static void abortQuietly(ClientSession session) {
        try {
            if (session.hasActiveTransaction()) {
                session.abortTransaction();
            }
        } catch (RuntimeException e) {
            LOG.debug("abortTransaction failed: {}", e.getClass().getSimpleName());
        }
    }
}
