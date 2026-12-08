package com.senior.pocketbank.admin;

import java.sql.SQLException;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.context.annotation.DependsOn;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.api.ApiException;
import com.senior.pocketbank.service.FixtureService;
import com.senior.pocketbank.service.TransferMetrics;
import com.senior.pocketbank.service.TransferService;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

/**
 * Token-protected administration: reset the fixture of THIS schema or database, read live statistics, zero the counters.
 * {@code @DependsOn("engineConfig")} makes a bad {@code pocketbank.persistence} fail with EngineConfig's clear message first.
 */
@RestController
@DependsOn("engineConfig")
public class AdminController {

    static final String RESET_CONFIRMATION = "RESET-POCKETBANK";

    private static final long DEFAULT_BALANCE_MINOR = 1_000_000L;
    private static final int DEFAULT_ACCOUNTS = 2;

    private static final Logger LOG = Logger.getLogger(AdminController.class.getName());

    /** Result of {@code POST /admin/fixture/reset}. */
    public record ResetResponse(int accounts, long balanceMinor, long totalMinor) {
    }

    /** Connection pool gauges; {@code -1} when the pool has not started yet. */
    public record PoolStats(int active, int idle, int pending, int total, int max) {
    }

    /** Result of {@code GET /admin/stats}: field order is part of the contract. */
    public record StatsResponse(String persistence, PoolStats pool, TransferMetrics.Snapshot transfers) {
    }

    /** Result of {@code POST /admin/stats/reset}. */
    public record StatsResetResponse(boolean reset) {
    }

    private final AdminAuth auth;
    private final FixtureService fixture;
    private final TransferService transfers;
    private final DataSource dataSource;

    public AdminController(AdminAuth auth, FixtureService fixture, TransferService transfers, DataSource dataSource) {
        this.auth = auth;
        this.fixture = fixture;
        this.transfers = transfers;
        this.dataSource = dataSource;
    }

    /** Destructive for THIS schema or database only, and only with the exact confirmation value. */
    @PostMapping("/admin/fixture/reset")
    public ResetResponse reset(
            @RequestHeader(name = "X-Admin-Token", required = false) String token,
            @RequestParam(name = "balanceMinor", required = false) String balanceText,
            @RequestParam(name = "accounts", required = false) String accountsText,
            @RequestParam(name = "confirm", required = false) String confirm) {
        // Numbers arrive as text so that authentication runs BEFORE any parameter binding or validation error can be returned.
        auth.require(token);
        if (!RESET_CONFIRMATION.equals(confirm)) {
            throw new ApiException(400, "invalid_request", "confirm=" + RESET_CONFIRMATION + " is required");
        }
        long balanceMinor = parseBalance(balanceText);
        int accounts = parseAccounts(accountsText);
        if (balanceMinor < 0L || balanceMinor > FixtureService.MAX_BALANCE_MINOR) {
            throw new ApiException(400, "invalid_request", "balanceMinor must be 0.." + FixtureService.MAX_BALANCE_MINOR);
        }
        if (accounts < FixtureService.MIN_ACCOUNTS || accounts > FixtureService.MAX_ACCOUNTS) {
            throw new ApiException(400, "invalid_request",
                    "accounts must be " + FixtureService.MIN_ACCOUNTS + ".." + FixtureService.MAX_ACCOUNTS);
        }
        fixture.reset(balanceMinor, accounts);
        LOG.info("admin fixture reset: accounts=" + accounts + " balanceMinor=" + balanceMinor);
        return new ResetResponse(accounts, balanceMinor, balanceMinor * accounts);
    }

    /** Absent means the default fixture balance; an empty or non-numeric value is a 400. */
    private static long parseBalance(String text) {
        if (text == null) {
            return DEFAULT_BALANCE_MINOR;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new ApiException(400, "invalid_request", "balanceMinor must be an integer 0.." + FixtureService.MAX_BALANCE_MINOR);
        }
    }

    /** Absent means two accounts; an empty or non-numeric value is a 400. */
    private static int parseAccounts(String text) {
        if (text == null) {
            return DEFAULT_ACCOUNTS;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ApiException(400, "invalid_request",
                    "accounts must be an integer " + FixtureService.MIN_ACCOUNTS + ".." + FixtureService.MAX_ACCOUNTS);
        }
    }

    @GetMapping("/admin/stats")
    public StatsResponse stats(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        return new StatsResponse(transfers.engine().name(), poolStats(), transfers.metrics().snapshot());
    }

    /** Zeroes the transfer counters (not the database). */
    @PostMapping("/admin/stats/reset")
    public StatsResetResponse resetStats(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        transfers.metrics().reset();
        return new StatsResetResponse(true);
    }

    /** The pool behind the DataSource bean, which may be wrapped by a proxy; null when it is not a Hikari pool. */
    private HikariDataSource hikari() {
        if (dataSource instanceof HikariDataSource direct) {
            return direct;
        }
        try {
            if (dataSource.isWrapperFor(HikariDataSource.class)) {
                return dataSource.unwrap(HikariDataSource.class);
            }
        } catch (SQLException e) {
            LOG.warning("cannot unwrap the DataSource: " + e.getClass().getSimpleName());
        }
        return null;
    }

    private PoolStats poolStats() {
        HikariDataSource hikari = hikari();
        if (hikari != null) {
            HikariPoolMXBean pool = hikari.getHikariPoolMXBean();
            if (pool != null) {
                return new PoolStats(pool.getActiveConnections(), pool.getIdleConnections(),
                        pool.getThreadsAwaitingConnection(), pool.getTotalConnections(), hikari.getMaximumPoolSize());
            }
            return new PoolStats(-1, -1, -1, -1, hikari.getMaximumPoolSize());
        }
        return new PoolStats(-1, -1, -1, -1, -1);
    }
}
