package com.senior.pocketbank.engine.mongo;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.senior.pocketbank.port.FixtureEngine;
import org.bson.Document;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Deterministic fixture for the MongoDB variant (UNVERIFIED, never run). The reset deletes every document of
 * {@code transfers}, {@code ledger_entries} and {@code counters} of THIS database (indexes stay), re-seeds the ledger counter,
 * upserts {@code ACC-A}, {@code ACC-B}, {@code ACC-C}, ... with the given balance as balance and opening balance (version 0)
 * and removes every account beyond the requested count. It is not atomic (three independent deletes); the admin endpoint is
 * guarded and meant for an idle system.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoFixtureEngine implements FixtureEngine {

    private final MongoDatabase database;
    private final Clock clock;
    private final MongoCollection<Document> accounts;
    private final MongoCollection<Document> transfers;
    private final MongoCollection<Document> ledger;
    private final MongoCollection<Document> counters;

    public MongoFixtureEngine(MongoDatabase database, Clock clock) {
        this.database = database;
        this.clock = clock;
        this.accounts = database.getCollection(MongoDocs.ACCOUNTS);
        this.transfers = database.getCollection(MongoDocs.TRANSFERS);
        this.ledger = database.getCollection(MongoDocs.LEDGER);
        this.counters = database.getCollection(MongoDocs.COUNTERS);
    }

    @Override
    public boolean isEmpty() {
        return accounts.find().first() == null;
    }

    @Override
    public void reset(long balanceMinor, int accountCount) {
        // Ledger first, then transfers: the reverse of the order in which a transfer writes them.
        ledger.deleteMany(new Document());
        transfers.deleteMany(new Document());
        counters.deleteMany(new Document());
        MongoConfig.seedLedgerCounter(database);

        Date now = Date.from(clock.instant());
        List<String> keep = new ArrayList<>();
        for (int i = 0; i < accountCount; i++) {
            char letter = (char) ('A' + i);
            String id = "ACC-" + letter;
            keep.add(id);
            Document doc = new Document("_id", id)
                    .append("holder", holder(i, letter))
                    .append("currency", "INR")
                    .append("balanceMinor", balanceMinor)
                    .append("openingMinor", balanceMinor)
                    .append("version", 0L)
                    .append("updatedAt", now);
            accounts.replaceOne(Filters.eq("_id", id), doc, new ReplaceOptions().upsert(true));
        }
        accounts.deleteMany(Filters.nin("_id", keep));
    }

    private static String holder(int index, char letter) {
        if (index == 0) {
            return "Asha Rao";
        }
        if (index == 1) {
            return "Bala Iyer";
        }
        return "Holder " + letter;
    }
}
