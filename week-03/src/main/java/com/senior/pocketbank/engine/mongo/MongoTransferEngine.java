package com.senior.pocketbank.engine.mongo;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.mongodb.MongoException;
import com.mongodb.MongoExecutionTimeoutException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.WriteConcern;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.domain.UnsupportedOptionException;
import com.senior.pocketbank.port.TransferEngine;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Document-database variant of the transfer write path (mongodb-driver-sync only). The whole MongoDB variant is UNVERIFIED:
 * it was written against the driver API from memory and never run.
 *
 * <p><b>Transactional mode</b> (the default): one {@link ClientSession} transaction with read concern SNAPSHOT and write
 * concern MAJORITY (needs a replica set). The driver's {@code withTransaction} helper is deliberately NOT used because its
 * internal retry would hide the retries the service counts; an attempt that hits a transient error is aborted and reported as
 * {@code RetryableTransferException(MONGO_TRANSIENT)}. MongoDB has no row locks and no isolation choice per transaction here:
 * {@code isolation} and {@code lockOrder} of the request are ignored (the two updates always run in account id order, which
 * keeps the write order stable) and the result reports isolation SNAPSHOT. Conflicts are detected by the server as
 * WriteConflict (code 112) and surface as a transient error. An UnknownTransactionCommitResult is also mapped to a retry:
 * the retry begins with the idempotency pre-check, which replays the transfer if the first commit did in fact succeed.
 *
 * <p>The ledger id comes from the {@code counters} collection ({@code $inc} inside the transaction). That makes one counter
 * document a global hot spot: concurrent transfers conflict on it and retry. The increment is the last write of a transaction
 * to keep the conflict window short; the limitation is real and is part of the lesson.
 *
 * <p><b>Non-transactional mode</b> ({@code options.transactional() == false}, CONDITIONAL_UPDATE only): no session, every
 * write is independent and durable on its own. The transfer document is inserted first (so the unique idempotency key still
 * guards concurrent duplicates), then debit, credit, ledger entries. A {@code failAt} thrown between the writes leaves the
 * earlier writes in place: with AFTER_DEBIT the debit stays and the credit never happens, and the reconciliation reports
 * INV-TOTAL, INV-LEDGER and INV-PAIRED as broken. That partial failure is the lab demonstration. Business failures detected
 * before any account write (unknown account, insufficient funds) leave nothing behind (the transfer document is removed).
 * The result reports isolation NONE.
 *
 * <p>PESSIMISTIC and UNSAFE_READ_MODIFY_WRITE are refused with {@link UnsupportedOptionException} before anything is written.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoTransferEngine implements TransferEngine {

    private static final Logger LOG = LoggerFactory.getLogger(MongoTransferEngine.class);

    private static final int DUPLICATE_KEY = 11000;
    private static final int WRITE_CONFLICT = 112;

    private static final FindOneAndUpdateOptions RETURN_AFTER =
            new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER);

    private final MongoClient client;
    private final Clock clock;
    private final TransactionOptions transactionOptions;
    private final MongoCollection<Document> accounts;
    private final MongoCollection<Document> transfers;
    private final MongoCollection<Document> ledger;
    private final MongoCollection<Document> counters;

    public MongoTransferEngine(
            MongoClient client,
            MongoDatabase database,
            Clock clock,
            @Value("${pocketbank.transaction-timeout-seconds:5}") int timeoutSeconds) {
        this.client = client;
        this.clock = clock;
        this.accounts = database.getCollection(MongoDocs.ACCOUNTS);
        this.transfers = database.getCollection(MongoDocs.TRANSFERS);
        this.ledger = database.getCollection(MongoDocs.LEDGER);
        this.counters = database.getCollection(MongoDocs.COUNTERS);
        this.transactionOptions = TransactionOptions.builder()
                .readConcern(ReadConcern.SNAPSHOT)
                .writeConcern(WriteConcern.MAJORITY)
                .maxCommitTime(timeoutSeconds * 1000L, TimeUnit.MILLISECONDS)
                .build();
    }

    @Override
    public String name() {
        return "mongo";
    }

    @Override
    public Set<Strategy> supportedStrategies() {
        return Set.of(Strategy.CONDITIONAL_UPDATE, Strategy.OPTIMISTIC);
    }

    @Override
    public boolean supportsNonTransactional() {
        return true;
    }

    @Override
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        if (options.strategy() != Strategy.CONDITIONAL_UPDATE && options.strategy() != Strategy.OPTIMISTIC) {
            throw new UnsupportedOptionException("strategy " + options.strategy() + " is not supported by the mongo adapter");
        }
        if (!options.transactional() && options.strategy() != Strategy.CONDITIONAL_UPDATE) {
            throw new UnsupportedOptionException("the non-transactional mongo mode supports only CONDITIONAL_UPDATE");
        }
        try {
            TransferResult known = replayOrConflict(command, options);
            if (known != null) {
                return known;
            }
            return options.transactional() ? transactional(command, options) : nonTransactional(command, options);
        } catch (RuntimeException e) {
            if (isDuplicateKey(e) || e instanceof InsufficientFundsException) {
                // Same key committed concurrently (our insert collided, or its debit made our guarded debit match nothing):
                // re-read OUTSIDE the failed transaction (the session is closed and aborted) so the loser ends as a replay.
                TransferResult known = replayAfterFailure(command, options, e);
                if (known != null) {
                    return known;
                }
            }
            throw translate(e);
        }
    }

    /**
     * Re-reads the key after a failed attempt (no session involved). Returns the replay, or null when the key is unknown (the
     * caller rethrows the original failure). An idempotency conflict or an incomplete earlier attempt (retryable) propagates;
     * any other lookup failure is attached to the original exception as suppressed and never masks it.
     */
    private TransferResult replayAfterFailure(TransferCommand cmd, TransferOptions opts, RuntimeException original) {
        try {
            return replayOrConflict(cmd, opts);
        } catch (IdempotencyConflictException | RetryableTransferException decided) {
            throw decided;
        } catch (RuntimeException lookupFailure) {
            original.addSuppressed(lookupFailure);
            return null;
        }
    }

    /** Both accounts must exist before any write, as in the JDBC adapter (unknown account is 404, never 422 or 500). */
    private void requireBothExist(Ops ops, TransferCommand cmd) {
        if (ops.find(accounts, Filters.eq("_id", cmd.from())) == null) {
            throw new UnknownAccountException("unknown account " + cmd.from());
        }
        if (ops.find(accounts, Filters.eq("_id", cmd.to())) == null) {
            throw new UnknownAccountException("unknown account " + cmd.to());
        }
    }

    // ------------------------------------------------------------------ transactional mode

    private TransferResult transactional(TransferCommand cmd, TransferOptions opts) {
        try (ClientSession session = client.startSession()) {
            boolean committed = false;
            try {
                session.startTransaction(transactionOptions);
                TransferResult result = transactionalBody(new Ops(session), cmd, opts, clock.instant());
                session.commitTransaction();
                committed = true;
                return result;
            } finally {
                if (!committed) {
                    abortQuietly(session);
                }
            }
        }
    }

    private TransferResult transactionalBody(Ops ops, TransferCommand cmd, TransferOptions opts, Instant now) {
        Date nowDate = Date.from(now);
        long[] balances = switch (opts.strategy()) {
            case CONDITIONAL_UPDATE -> conditionalUpdate(ops, cmd, opts, nowDate);
            case OPTIMISTIC -> optimistic(ops, cmd, opts, nowDate);
            default -> throw new UnsupportedOptionException(
                    "strategy " + opts.strategy() + " is not supported by the mongo adapter");
        };
        String transferId = UUID.randomUUID().toString();
        ops.insertOne(transfers, transferDocument(transferId, cmd, nowDate));
        insertLedger(ops, transferId, cmd, balances[0], balances[1], nowDate);
        failIf(opts, FailAt.AFTER_LEDGER);
        return result(transferId, cmd, balances[0], balances[1], "SNAPSHOT");
    }

    /** Guarded findOneAndUpdate for the debit; the two updates run in account id order (lockOrder is ignored here). */
    private long[] conditionalUpdate(Ops ops, TransferCommand cmd, TransferOptions opts, Date nowDate) {
        requireBothExist(ops, cmd);
        boolean debitFirst = cmd.from().compareTo(cmd.to()) <= 0;
        long fromBalance = 0;
        long toBalance = 0;
        for (int step = 0; step < 2; step++) {
            if (step == 1) {
                gap(opts);
            }
            if ((step == 0) == debitFirst) {
                fromBalance = debit(ops, cmd.from(), cmd.amountMinor(), nowDate);
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                toBalance = credit(ops, cmd.to(), cmd.amountMinor(), nowDate);
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {fromBalance, toBalance};
    }

    /** Reads both documents, checks funds in Java, then writes each with a version filter (id order, lockOrder ignored). */
    private long[] optimistic(Ops ops, TransferCommand cmd, TransferOptions opts, Date nowDate) {
        Document fromDoc = ops.find(accounts, Filters.eq("_id", cmd.from()));
        Document toDoc = ops.find(accounts, Filters.eq("_id", cmd.to()));
        if (fromDoc == null) {
            throw new UnknownAccountException("unknown account " + cmd.from());
        }
        if (toDoc == null) {
            throw new UnknownAccountException("unknown account " + cmd.to());
        }
        long fromBalance = MongoDocs.num(fromDoc, "balanceMinor");
        if (fromBalance < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        long newFrom = fromBalance - cmd.amountMinor();
        long newTo = MongoDocs.num(toDoc, "balanceMinor") + cmd.amountMinor();
        long fromVersion = MongoDocs.num(fromDoc, "version");
        long toVersion = MongoDocs.num(toDoc, "version");

        boolean debitFirst = cmd.from().compareTo(cmd.to()) <= 0;
        for (int step = 0; step < 2; step++) {
            if (step == 1) {
                gap(opts);
            }
            if ((step == 0) == debitFirst) {
                versionedWrite(ops, cmd.from(), fromVersion, newFrom, nowDate);
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                versionedWrite(ops, cmd.to(), toVersion, newTo, nowDate);
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {newFrom, newTo};
    }

    private void versionedWrite(Ops ops, String accountId, long expectedVersion, long newBalance, Date nowDate) {
        UpdateResult updated = ops.updateOne(
                accounts,
                Filters.and(Filters.eq("_id", accountId), Filters.eq("version", expectedVersion)),
                Updates.combine(
                        Updates.set("balanceMinor", newBalance), Updates.inc("version", 1L), Updates.set("updatedAt", nowDate)));
        if (updated.getMatchedCount() == 0) {
            throw new RetryableTransferException(
                    RetryableTransferException.Kind.VERSION_CONFLICT, "stale account version", null);
        }
    }

    // ------------------------------------------------------------------ non-transactional mode

    private TransferResult nonTransactional(TransferCommand cmd, TransferOptions opts) {
        Ops ops = new Ops(null);
        Date nowDate = Date.from(clock.instant());
        // Validate existence before the first write, so an unknown account leaves nothing behind.
        requireBothExist(ops, cmd);
        String transferId = UUID.randomUUID().toString();
        // Claims the idempotency key first: the unique index is the only guard without a transaction.
        ops.insertOne(transfers, transferDocument(transferId, cmd, nowDate));

        long fromBalance;
        try {
            fromBalance = debit(ops, cmd.from(), cmd.amountMinor(), nowDate);
        } catch (InsufficientFundsException | UnknownAccountException e) {
            removeTransferQuietly(transferId); // nothing moved yet: do not leave a transfer document without effect
            throw e;
        }
        // No lock is held between independent writes, so request order (debit then credit) is used: this is what makes the
        // partial-failure demonstration readable.
        failIf(opts, FailAt.AFTER_DEBIT);
        gap(opts);
        long toBalance = credit(ops, cmd.to(), cmd.amountMinor(), nowDate);
        failIf(opts, FailAt.AFTER_CREDIT);
        insertLedger(ops, transferId, cmd, fromBalance, toBalance, nowDate);
        failIf(opts, FailAt.AFTER_LEDGER);
        return result(transferId, cmd, fromBalance, toBalance, "NONE");
    }

    private void removeTransferQuietly(String transferId) {
        try {
            transfers.deleteOne(Filters.eq("_id", transferId));
        } catch (RuntimeException e) {
            LOG.warn("could not remove the transfer document {} after a rejected transfer: {}", transferId, e.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------ writes shared by both modes

    private long debit(Ops ops, String accountId, long amount, Date nowDate) {
        Document after = ops.findOneAndUpdate(
                accounts,
                Filters.and(Filters.eq("_id", accountId), Filters.gte("balanceMinor", amount)),
                Updates.combine(
                        Updates.inc("balanceMinor", -amount), Updates.inc("version", 1L), Updates.set("updatedAt", nowDate)),
                RETURN_AFTER);
        if (after == null) {
            // No match: the account is missing or the guard failed. Nothing was written by this statement.
            if (ops.find(accounts, Filters.eq("_id", accountId)) != null) {
                throw new InsufficientFundsException("insufficient funds in " + accountId);
            }
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return MongoDocs.num(after, "balanceMinor");
    }

    private long credit(Ops ops, String accountId, long amount, Date nowDate) {
        Document after = ops.findOneAndUpdate(
                accounts,
                Filters.eq("_id", accountId),
                Updates.combine(
                        Updates.inc("balanceMinor", amount), Updates.inc("version", 1L), Updates.set("updatedAt", nowDate)),
                RETURN_AFTER);
        if (after == null) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return MongoDocs.num(after, "balanceMinor");
    }

    private static Document transferDocument(String transferId, TransferCommand cmd, Date nowDate) {
        return new Document("_id", transferId)
                .append("idempotencyKey", cmd.idempotencyKey())
                .append("from", cmd.from())
                .append("to", cmd.to())
                .append("amountMinor", cmd.amountMinor())
                .append("createdAt", nowDate);
    }

    /** Takes two consecutive ledger ids from the counter, then inserts DEBIT (first id) and CREDIT (second id). */
    private void insertLedger(
            Ops ops, String transferId, TransferCommand cmd, long fromBalance, long toBalance, Date nowDate) {
        Document counter = ops.findOneAndUpdate(
                counters,
                Filters.eq("_id", MongoDocs.LEDGER_COUNTER_ID),
                Updates.inc("seq", 2L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        long creditId = MongoDocs.num(counter, "seq");
        long debitId = creditId - 1;
        ops.insertOne(ledger, ledgerDocument(debitId, transferId, cmd.from(), "DEBIT", cmd.amountMinor(), fromBalance, nowDate));
        ops.insertOne(ledger, ledgerDocument(creditId, transferId, cmd.to(), "CREDIT", cmd.amountMinor(), toBalance, nowDate));
    }

    private static Document ledgerDocument(
            long id, String transferId, String accountId, String direction, long amount, long balanceAfter, Date nowDate) {
        return new Document("_id", id)
                .append("transferId", transferId)
                .append("accountId", accountId)
                .append("direction", direction)
                .append("amountMinor", amount)
                .append("balanceAfterMinor", balanceAfter)
                .append("createdAt", nowDate);
    }

    private static TransferResult result(String transferId, TransferCommand cmd, long fromBalance, long toBalance, String label) {
        return new TransferResult(
                transferId, cmd.from(), cmd.to(), cmd.amountMinor(), fromBalance, toBalance, false, 1, label);
    }

    // ------------------------------------------------------------------ idempotency

    /** Replay for a known key with the same parameters, conflict for different ones, null for a new key. */
    private TransferResult replayOrConflict(TransferCommand cmd, TransferOptions opts) {
        Document stored = transfers.find(Filters.eq("idempotencyKey", cmd.idempotencyKey())).first();
        if (stored == null) {
            return null;
        }
        if (!cmd.from().equals(stored.getString("from"))
                || !cmd.to().equals(stored.getString("to"))
                || MongoDocs.num(stored, "amountMinor") != cmd.amountMinor()) {
            throw new IdempotencyConflictException("the idempotency key was already used with different parameters");
        }
        String transferId = stored.getString("_id");
        Long fromBalanceOrNull = null;
        Long toBalanceOrNull = null;
        List<Document> entries = ledger.find(Filters.eq("transferId", transferId)).into(new ArrayList<>());
        for (Document entry : entries) {
            if ("DEBIT".equals(entry.getString("direction"))) {
                fromBalanceOrNull = MongoDocs.num(entry, "balanceAfterMinor");
            } else if ("CREDIT".equals(entry.getString("direction"))) {
                toBalanceOrNull = MongoDocs.num(entry, "balanceAfterMinor");
            }
        }
        if (fromBalanceOrNull == null || toBalanceOrNull == null) {
            // Non-transactional mode only: the first attempt is still running (the transfer document is written first) or
            // failed half-way. Never invent balances; the client or the service may retry later with the same key.
            throw new RetryableTransferException(
                    RetryableTransferException.Kind.MONGO_TRANSIENT,
                    "the earlier attempt with this idempotency key is incomplete (its ledger entries are missing); retry later",
                    null);
        }
        long fromBalance = fromBalanceOrNull;
        long toBalance = toBalanceOrNull;
        return new TransferResult(
                transferId, cmd.from(), cmd.to(), cmd.amountMinor(), fromBalance, toBalance, true, 1,
                opts.transactional() ? "SNAPSHOT" : "NONE");
    }

    // ------------------------------------------------------------------ errors and helpers

    private static boolean isDuplicateKey(RuntimeException e) {
        return e instanceof MongoException mongo && mongo.getCode() == DUPLICATE_KEY;
    }

    /**
     * TransientTransactionError (the server asks for a whole new attempt), WriteConflict (code 112) and
     * UnknownTransactionCommitResult are retried by the service as MONGO_TRANSIENT; timeouts and socket failures become
     * {@link MongoUnavailableException} (503 db_busy); everything else passes through.
     */
    private static RuntimeException translate(RuntimeException e) {
        if (e instanceof MongoException mongo
                && (mongo.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL)
                        || mongo.hasErrorLabel(MongoException.UNKNOWN_TRANSACTION_COMMIT_RESULT_LABEL)
                        || mongo.getCode() == WRITE_CONFLICT)) {
            return new RetryableTransferException(
                    RetryableTransferException.Kind.MONGO_TRANSIENT, "transient MongoDB transaction error", e);
        }
        if (e instanceof MongoTimeoutException
                || e instanceof MongoSocketException
                || e instanceof MongoExecutionTimeoutException) {
            // Fixed message: the driver's text can name hosts; the original stays as the cause for server-side logs only.
            return new MongoUnavailableException("MongoDB did not answer in time or the connection failed", e);
        }
        return e;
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

    private static void failIf(TransferOptions opts, FailAt point) {
        if (opts.failAt() == point) {
            throw new InjectedFailureException("injected failure " + point);
        }
    }

    private static void gap(TransferOptions opts) {
        if (opts.gapMs() <= 0) {
            return;
        }
        try {
            Thread.sleep(opts.gapMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted during the lab gap", e);
        }
    }

    /** Runs each operation inside the session when there is one, and as an independent write when the session is null. */
    private static final class Ops {

        private final ClientSession session;

        Ops(ClientSession session) {
            this.session = session;
        }

        Document find(MongoCollection<Document> collection, Bson filter) {
            return session == null ? collection.find(filter).first() : collection.find(session, filter).first();
        }

        Document findOneAndUpdate(
                MongoCollection<Document> collection, Bson filter, Bson update, FindOneAndUpdateOptions options) {
            return session == null
                    ? collection.findOneAndUpdate(filter, update, options)
                    : collection.findOneAndUpdate(session, filter, update, options);
        }

        UpdateResult updateOne(MongoCollection<Document> collection, Bson filter, Bson update) {
            return session == null ? collection.updateOne(filter, update) : collection.updateOne(session, filter, update);
        }

        void insertOne(MongoCollection<Document> collection, Document document) {
            if (session == null) {
                collection.insertOne(document);
            } else {
                collection.insertOne(session, document);
            }
        }
    }
}
