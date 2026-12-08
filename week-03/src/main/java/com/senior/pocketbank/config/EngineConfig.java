package com.senior.pocketbank.config;

import java.util.Set;
import java.util.logging.Logger;

import org.springframework.context.annotation.Configuration;

import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.Strategy;

import jakarta.annotation.PostConstruct;

/**
 * Startup validation of the settings that decide how money moves. A flawed or unbounded choice cannot be selected by accident:
 * the application refuses to start (IllegalStateException with a clear message) instead of running it.
 *
 * <ul>
 *   <li>{@code pocketbank.persistence} must be jdbc, jpa or mongo;</li>
 *   <li>{@code UNSAFE_READ_MODIFY_WRITE} and {@code LockOrder.REQUEST} as DEFAULTS need {@code pocketbank.lab.enabled=true}
 *       (the per-request lab options {@code gapMs} and {@code failAt} exist only on the lab endpoint, which exists only in lab
 *       mode, so they have no default to validate);</li>
 *   <li>retry and timeout settings must be sane (bounded).</li>
 * </ul>
 */
@Configuration
public class EngineConfig {

    private static final Logger LOG = Logger.getLogger(EngineConfig.class.getName());
    private static final Set<String> PERSISTENCE = Set.of("jdbc", "jpa", "mongo");

    private final PocketBankProperties props;

    public EngineConfig(PocketBankProperties props) {
        this.props = props;
    }

    @PostConstruct
    void validate() {
        if (props.persistence() == null || !PERSISTENCE.contains(props.persistence())) {
            throw new IllegalStateException(
                    "pocketbank.persistence must be one of jdbc, jpa, mongo (lower case), was: " + props.persistence());
        }
        if (props.transfer() == null || props.transfer().strategy() == null || props.transfer().isolation() == null
                || props.transfer().lockOrder() == null) {
            throw new IllegalStateException(
                    "pocketbank.transfer.strategy, .isolation and .lock-order must all be set (see application.properties)");
        }
        boolean lab = props.lab() != null && props.lab().enabled();
        if (props.transfer().strategy() == Strategy.UNSAFE_READ_MODIFY_WRITE && !lab) {
            throw new IllegalStateException(
                    "pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE is a flawed lab baseline and requires pocketbank.lab.enabled=true");
        }
        if (props.transfer().lockOrder() == LockOrder.REQUEST && !lab) {
            throw new IllegalStateException(
                    "pocketbank.transfer.lock-order=REQUEST can deadlock and requires pocketbank.lab.enabled=true");
        }
        if (props.transactionTimeoutSeconds() < 1 || props.transactionTimeoutSeconds() > 60) {
            throw new IllegalStateException("pocketbank.transaction-timeout-seconds must be 1..60, was: "
                    + props.transactionTimeoutSeconds());
        }
        if (props.retry() == null) {
            throw new IllegalStateException("pocketbank.retry.* must be set (see application.properties)");
        }
        PocketBankProperties.Retry retry = props.retry();
        if (retry.maxAttempts() < 1 || retry.maxAttempts() > 20) {
            throw new IllegalStateException("pocketbank.retry.max-attempts must be 1..20, was: " + retry.maxAttempts());
        }
        if (retry.baseBackoffMs() < 1 || retry.baseBackoffMs() > 10_000) {
            throw new IllegalStateException("pocketbank.retry.base-backoff-ms must be 1..10000, was: " + retry.baseBackoffMs());
        }
        if (retry.maxBackoffMs() < retry.baseBackoffMs() || retry.maxBackoffMs() > 10_000) {
            throw new IllegalStateException(
                    "pocketbank.retry.max-backoff-ms must be >= base-backoff-ms and <= 10000, was: " + retry.maxBackoffMs());
        }
        if (props.fixture() == null || props.fixture().balanceMinor() < 0 || props.fixture().balanceMinor() > 100_000_000L
                || props.fixture().accounts() < 2 || props.fixture().accounts() > 20) {
            throw new IllegalStateException(
                    "pocketbank.fixture.balance-minor must be 0..100000000 and pocketbank.fixture.accounts 2..20");
        }
        if ("mongo".equals(props.persistence())
                && (props.mongo() == null || isBlank(props.mongo().uri()) || isBlank(props.mongo().database()))) {
            throw new IllegalStateException("pocketbank.persistence=mongo needs pocketbank.mongo.uri and pocketbank.mongo.database");
        }
        LOG.info("effective settings: persistence=" + props.persistence() + " strategy=" + props.transfer().strategy()
                + " isolation=" + props.transfer().isolation() + " lockOrder=" + props.transfer().lockOrder()
                + " lab=" + lab + " maxAttempts=" + retry.maxAttempts()
                + " txTimeoutSeconds=" + props.transactionTimeoutSeconds());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
