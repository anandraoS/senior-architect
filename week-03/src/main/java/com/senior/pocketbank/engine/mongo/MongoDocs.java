package com.senior.pocketbank.engine.mongo;

import java.time.Instant;
import java.util.Date;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import org.bson.Document;

/**
 * Collection names, the ledger counter id and the document-to-record mapping shared by the three MongoDB engines. Money is
 * always stored as a BSON int64 (a Java {@code long}); reads go through {@link #num} so a value that some tool stored as int32
 * still reads correctly.
 */
final class MongoDocs {

    static final String ACCOUNTS = "accounts";
    static final String TRANSFERS = "transfers";
    static final String LEDGER = "ledger_entries";
    static final String COUNTERS = "counters";

    /** Id of the single counter document that hands out ledger entry ids. */
    static final String LEDGER_COUNTER_ID = "ledger";

    private MongoDocs() {
    }

    static long num(Document doc, String field) {
        Object value = doc.get(field);
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("document field " + field + " is not a number");
    }

    static Account toAccount(Document doc) {
        return new Account(
                doc.getString("_id"),
                doc.getString("holder"),
                doc.getString("currency"),
                num(doc, "balanceMinor"),
                num(doc, "openingMinor"),
                num(doc, "version"));
    }

    static LedgerEntry toLedgerEntry(Document doc) {
        Date created = doc.getDate("createdAt");
        return new LedgerEntry(
                num(doc, "_id"),
                doc.getString("transferId"),
                doc.getString("accountId"),
                doc.getString("direction"),
                num(doc, "amountMinor"),
                num(doc, "balanceAfterMinor"),
                created == null ? Instant.EPOCH : created.toInstant());
    }
}
