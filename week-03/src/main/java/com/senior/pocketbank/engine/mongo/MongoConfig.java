package com.senior.pocketbank.engine.mongo;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MongoDB wiring, active only when {@code pocketbank.persistence=mongo}. The whole MongoDB variant is UNVERIFIED (never run).
 *
 * <p>Credentials: {@code pocketbank.mongo.uri} names the user but carries NO password; the password comes from the
 * environment variable {@code PB_MONGO_ROOT_PASSWORD} and is attached through {@link MongoCredential}; the user name is read
 * from the URI user-info and the authentication database from {@code pocketbank.mongo.auth-source} (default {@code admin}).
 * Neither the URI nor the
 * password is ever logged, and error messages here do not repeat them. The application uses the root user of the lab
 * container (known limitation 17: a dedicated least-privilege role would be the production choice).
 *
 * <p>Startup also creates the indexes the engines rely on (idempotent {@code createIndex}): the UNIQUE index on
 * {@code transfers.idempotencyKey} is the MongoDB equivalent of the PostgreSQL constraint behind INV-ONCE. Startup therefore
 * fails fast (server selection timeout 3 s) when MongoDB is unreachable.
 */
@Configuration
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "mongo")
public class MongoConfig {

    @Bean(destroyMethod = "close")
    public MongoClient mongoClient(
            @Value("${pocketbank.mongo.uri}") String uri,
            @Value("${pocketbank.mongo.auth-source:admin}") String authSource,
            @Value("${PB_MONGO_ROOT_PASSWORD:}") String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalStateException(
                    "pocketbank.persistence=mongo needs the environment variable PB_MONGO_ROOT_PASSWORD (it is empty)");
        }
        if (authSource == null || authSource.isBlank()) {
            throw new IllegalStateException("pocketbank.mongo.auth-source must not be blank");
        }
        // The user name comes from the standard java.net.URI user-info (no dependence on how the driver parses a user-only
        // URI), the authentication database from its own property. Failure messages never repeat the URI.
        String rawUserInfo;
        String user;
        try {
            URI parsed = URI.create(uri);
            rawUserInfo = parsed.getRawUserInfo();
            user = parsed.getUserInfo();
        } catch (IllegalArgumentException e) {
            // Deliberately not chained: the parser's message quotes the URI.
            throw new IllegalStateException("pocketbank.mongo.uri is not a valid MongoDB connection string");
        }
        if (user == null || user.isBlank()) {
            throw new IllegalStateException("pocketbank.mongo.uri must name the user (without a password)");
        }
        if (rawUserInfo.indexOf(':') >= 0) {
            throw new IllegalStateException("pocketbank.mongo.uri must not contain a password; use PB_MONGO_ROOT_PASSWORD");
        }
        ConnectionString connectionString;
        try {
            connectionString = new ConnectionString(withoutUserInfo(uri));
        } catch (IllegalArgumentException e) {
            // Deliberately not chained: the parser's message can quote parts of the URI.
            throw new IllegalStateException("pocketbank.mongo.uri is not a valid MongoDB connection string");
        }

        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(connectionString)
                .credential(MongoCredential.createCredential(user, authSource, password.toCharArray()))
                .applyToClusterSettings(cluster -> cluster.serverSelectionTimeout(3000, TimeUnit.MILLISECONDS))
                .build();
        return MongoClients.create(settings);
    }

    /**
     * Removes the {@code user@} part from the authority of a connection string by plain string manipulation, so the driver's
     * parser never sees a user name (the credential is attached explicitly instead). A URI without user-info is returned as is.
     */
    static String withoutUserInfo(String uri) {
        int schemeEnd = uri.indexOf("://");
        if (schemeEnd < 0) {
            return uri;
        }
        int authorityStart = schemeEnd + 3;
        int authorityEnd = uri.length();
        for (int i = authorityStart; i < uri.length(); i++) {
            char c = uri.charAt(i);
            if (c == '/' || c == '?' || c == '#') {
                authorityEnd = i;
                break;
            }
        }
        int at = uri.lastIndexOf('@', authorityEnd - 1);
        if (at < authorityStart) {
            return uri;
        }
        return uri.substring(0, authorityStart) + uri.substring(at + 1);
    }

    @Bean
    public MongoDatabase mongoDatabase(
            MongoClient client, @Value("${pocketbank.mongo.database:pocketbank}") String databaseName) {
        MongoDatabase database = client.getDatabase(databaseName);
        initialise(database);
        return database;
    }

    /** Creates collections, indexes and the ledger counter if they are missing; safe to run on every start. */
    static void initialise(MongoDatabase database) {
        List<String> existing = database.listCollectionNames().into(new ArrayList<>());
        for (String name : List.of(MongoDocs.ACCOUNTS, MongoDocs.TRANSFERS, MongoDocs.LEDGER, MongoDocs.COUNTERS)) {
            if (!existing.contains(name)) {
                database.createCollection(name);
            }
        }
        database.getCollection(MongoDocs.TRANSFERS)
                .createIndex(Indexes.ascending("idempotencyKey"), new IndexOptions().unique(true));
        MongoCollection<Document> ledger = database.getCollection(MongoDocs.LEDGER);
        ledger.createIndex(Indexes.compoundIndex(Indexes.ascending("accountId"), Indexes.descending("_id")));
        ledger.createIndex(Indexes.ascending("transferId"));
        seedLedgerCounter(database);
    }

    /** The counter document must exist before transactions run, so that no transaction has to insert it concurrently. */
    static void seedLedgerCounter(MongoDatabase database) {
        database.getCollection(MongoDocs.COUNTERS).updateOne(
                Filters.eq("_id", MongoDocs.LEDGER_COUNTER_ID),
                Updates.setOnInsert("seq", 0L),
                new UpdateOptions().upsert(true));
    }
}
