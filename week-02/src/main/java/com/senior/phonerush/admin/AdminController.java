package com.senior.phonerush.admin;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.admission.AdmissionGate;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.service.ExpiryService;
import com.senior.phonerush.service.FixtureService;
import com.senior.phonerush.config.PhoneRushProperties;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

/** Token-protected administration: run the expiry sweep, reset the fixture of this schema, read live statistics. */
@RestController
public class AdminController {

    static final String RESET_CONFIRMATION = "RESET-PHONERUSH";

    private static final Logger LOG = Logger.getLogger(AdminController.class.getName());

    /** Result of {@code POST /admin/expire}. */
    public record ExpireResponse(int expired) {
    }

    /** Result of {@code POST /admin/fixture/reset}. */
    public record ResetResponse(String sku, int stock, int shoppers) {
    }

    /** Connection pool gauges; {@code -1} when the pool has not started yet. */
    public record PoolStats(int active, int idle, int pending, int total, int max) {
    }

    /** Expiry counters. */
    public record ExpiryStats(long expiredTotal, String lastRunAt, boolean workerEnabled) {
    }

    /** Result of {@code GET /admin/stats}. */
    public record StatsResponse(
            Map<String, AdmissionGate.Stats> admission, PoolStats pool, boolean virtualThreads,
            ExpiryStats expiry) {
    }

    private final AdminAuth auth;
    private final ExpiryService expiry;
    private final FixtureService fixture;
    private final Admission admission;
    private final DataSource dataSource;
    private final Clock clock;
    private final PhoneRushProperties props;

    public AdminController(
            AdminAuth auth, ExpiryService expiry, FixtureService fixture, Admission admission,
            DataSource dataSource, Clock clock, PhoneRushProperties props) {
        this.auth = auth;
        this.expiry = expiry;
        this.fixture = fixture;
        this.admission = admission;
        this.dataSource = dataSource;
        this.clock = clock;
        this.props = props;
    }

    /** Runs one expiry sweep now (deterministic alternative to waiting for the worker). */
    @PostMapping("/admin/expire")
    public ExpireResponse expire(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        int released = expiry.expireDue(clock.instant(), props.expiry().batch());
        LOG.info("admin expire: released=" + released);
        return new ExpireResponse(released);
    }

    /** Destructive for THIS schema only, and only with the exact confirmation value. */
    @PostMapping("/admin/fixture/reset")
    public ResetResponse reset(
            @RequestHeader(name = "X-Admin-Token", required = false) String token,
            @RequestParam(name = "stock", defaultValue = "3") int stock,
            @RequestParam(name = "confirm", required = false) String confirm) {
        auth.require(token);
        if (!RESET_CONFIRMATION.equals(confirm)) {
            throw new ApiException(400, "invalid_request", "confirm=" + RESET_CONFIRMATION + " is required");
        }
        int applied = fixture.reset(stock);
        LOG.info("admin fixture reset: stock=" + applied);
        return new ResetResponse(fixture.sku(), applied, FixtureService.SHOPPERS);
    }

    @GetMapping("/admin/stats")
    public StatsResponse stats(@RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        Map<String, AdmissionGate.Stats> lanes = new LinkedHashMap<>();
        lanes.put("checkout", admission.checkout().stats());
        lanes.put("read", admission.read().stats());
        return new StatsResponse(
                lanes, poolStats(), Thread.currentThread().isVirtual(),
                new ExpiryStats(expiry.expiredTotal(),
                        expiry.lastRunAt() == null ? null : expiry.lastRunAt().toString(),
                        props.expiry().workerEnabled()));
    }

    private PoolStats poolStats() {
        if (dataSource instanceof HikariDataSource hikari) {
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
