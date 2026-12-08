package com.senior.pocketbank.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.Strategy;

/**
 * Typed view of the {@code pocketbank.*} properties. Defaults live in {@code application.properties}; the nested records only
 * describe the shape. Unsafe or unbounded choices are validated in {@link EngineConfig}, not here. Registered by
 * {@code @ConfigurationPropertiesScan} on the application class.
 *
 * @param persistence               {@code jdbc} (default), {@code jpa} or {@code mongo}: which adapter writes transfers
 * @param transactionTimeoutSeconds upper bound of one transfer attempt
 * @param transfer                  default strategy, isolation and lock order of {@code POST /transfers}
 * @param retry                     retry policy for retryable failures
 * @param fixture                   the startup fixture
 * @param lab                       lab switch
 * @param admin                     administration token (empty means admin disabled)
 * @param mongo                     MongoDB connection settings (the password is never a property)
 */
@ConfigurationProperties(prefix = "pocketbank")
public record PocketBankProperties(
        String persistence, int transactionTimeoutSeconds, Transfer transfer, Retry retry, Fixture fixture, Lab lab,
        Admin admin, Mongo mongo) {

    /** Defaults for the production transfer endpoint. */
    public record Transfer(Strategy strategy, Isolation isolation, LockOrder lockOrder) {
    }

    /** At most {@code maxAttempts} attempts; backoff ceiling {@code min(maxBackoffMs, baseBackoffMs * 2^(attempt-1))}. */
    public record Retry(int maxAttempts, long baseBackoffMs, long maxBackoffMs) {
    }

    /** Fixture seeded when the accounts table is empty. */
    public record Fixture(long balanceMinor, int accounts) {
    }

    /** Lab endpoints and unsafe defaults exist only when {@code enabled} is true. */
    public record Lab(boolean enabled) {
    }

    /** Administration token; empty disables the admin endpoints. */
    public record Admin(String token) {

        /** Masks the token so that logging a whole {@link PocketBankProperties} can never leak it. */
        @Override
        public String toString() {
            return "Admin[token=***]";
        }
    }

    /** MongoDB variant: connection URI without password, and the database name. */
    public record Mongo(String uri, String database) {
    }
}
