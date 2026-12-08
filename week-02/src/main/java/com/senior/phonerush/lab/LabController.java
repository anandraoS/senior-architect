package com.senior.phonerush.lab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.repo.InventoryRepository;

import jakarta.annotation.PreDestroy;

/**
 * LAB-ONLY endpoints that deliberately misbehave so that connection pools, deadlines, pinning and context propagation can
 * be observed. The whole controller exists only when {@code phonerush.lab.enabled=true} (otherwise the paths answer 404),
 * and the server is bound to 127.0.0.1. Every duration is capped at 5000 ms.
 */
@RestController
@ConditionalOnProperty(prefix = "phonerush.lab", name = "enabled", havingValue = "true")
public class LabController {

    private static final int MAX_MS = 5000;
    private static final int STRIPES = 64;

    /** Result of {@code /lab/hold}. */
    public record HoldResponse(int heldMs) {
    }

    /** Result of {@code /lab/slow} when the statement finished before its deadline. */
    public record SlowResponse(int sleptMs, int deadlineMs) {
    }

    /** Result of {@code /lab/pin} and {@code /lab/nopin}. */
    public record PinResponse(String variant, int ms, boolean virtualThread) {
    }

    /** What request id each kind of thread saw; {@code none} means the context did not reach that thread. */
    public record ContextResponse(
            String requestThread, String naivePlatform, String wrappedPlatform, String naiveVirtual,
            String wrappedVirtual) {
    }

    private final Admission admission;
    private final InventoryRepository inventory;
    private final TransactionTemplate readTx;
    private final DataSource dataSource;
    private final Object[] monitors = new Object[STRIPES];
    private final ReentrantLock[] locks = new ReentrantLock[STRIPES];
    private final AtomicInteger stripe = new AtomicInteger();
    private final ExecutorService platformPool = Executors.newFixedThreadPool(2, daemonFactory("lab-platform-"));
    private final ExecutorService virtualPool = Executors.newVirtualThreadPerTaskExecutor();

    public LabController(
            Admission admission, InventoryRepository inventory, PlatformTransactionManager txManager,
            DataSource dataSource) {
        this.admission = admission;
        this.inventory = inventory;
        this.readTx = new TransactionTemplate(txManager);
        this.readTx.setReadOnly(true);
        this.readTx.setTimeout(10);
        this.dataSource = dataSource;
        for (int i = 0; i < STRIPES; i++) {
            monitors[i] = new Object();
            locks[i] = new ReentrantLock();
        }
    }

    @PreDestroy
    void shutdown() {
        platformPool.shutdownNow();
        virtualPool.shutdownNow();
    }

    /**
     * Holds one pooled connection for {@code ms} inside a read-only transaction ({@code pg_sleep} runs in PostgreSQL). Uses
     * the read admission lane. The read-only transaction has a 10 s timeout, which Spring also applies as the statement
     * timeout inside the transaction, so the default 2 s query timeout does NOT cut a hold here (it does cut statements
     * that run outside a transaction template).
     */
    @GetMapping("/lab/hold")
    public HoldResponse hold(@RequestParam("ms") int ms) {
        checkMs(ms);
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> readTx.execute(status -> {
            inventory.sleep(ms / 1000.0);
            return new HoldResponse(ms);
        }));
    }

    /**
     * A statement with its own server-side deadline: {@code SET LOCAL statement_timeout} makes PostgreSQL cancel the query
     * (SQLSTATE 57014) after {@code deadlineMs}, which is mapped to 504. This shows real cancellation. A client that merely
     * disconnects cancels nothing: see scenario S02-10.
     */
    @GetMapping("/lab/slow")
    public SlowResponse slow(@RequestParam("ms") int ms, @RequestParam(name = "deadlineMs", defaultValue = "0") int deadlineMs) {
        checkMs(ms);
        if (deadlineMs < 0 || deadlineMs > MAX_MS) {
            throw new ApiException(400, "invalid_request", "deadlineMs must be 0.." + MAX_MS);
        }
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> runSlow(ms, deadlineMs));
    }

    private SlowResponse runSlow(int ms, int deadlineMs) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (deadlineMs > 0) {
                    try (Statement statement = connection.createStatement()) {
                        statement.execute("SET LOCAL statement_timeout = " + deadlineMs);
                    }
                }
                try (PreparedStatement sleep = connection.prepareStatement("SELECT pg_sleep(?)")) {
                    sleep.setDouble(1, ms / 1000.0);
                    sleep.execute();
                }
                connection.commit();
                return new SlowResponse(ms, deadlineMs);
            } catch (SQLException e) {
                connection.rollback();
                if ("57014".equals(e.getSQLState())) {
                    throw new ApiException(504, "deadline_exceeded", "the statement was cancelled by its deadline");
                }
                throw new ApiException(503, "db_busy", "database error while running the slow statement");
            }
        } catch (SQLException e) {
            throw new ApiException(503, "db_busy", "no database connection available");
        }
    }

    /**
     * Waits {@code ms} while holding a {@code synchronized} monitor. On Java 21 a virtual thread that blocks inside
     * {@code synchronized} is PINNED to its carrier thread, so with few carriers the whole server stalls. Striped monitors
     * keep contention low and prevent the JIT from eliding the lock.
     */
    @GetMapping("/lab/pin")
    public PinResponse pin(@RequestParam("ms") int ms) throws InterruptedException {
        checkMs(ms);
        synchronized (monitors[Math.floorMod(stripe.getAndIncrement(), STRIPES)]) {
            Thread.sleep(ms);
        }
        return new PinResponse("synchronized", ms, Thread.currentThread().isVirtual());
    }

    /** The same wait with {@link ReentrantLock}: a virtual thread unmounts while it sleeps, so no carrier is pinned. */
    @GetMapping("/lab/nopin")
    public PinResponse nopin(@RequestParam("ms") int ms) throws InterruptedException {
        checkMs(ms);
        ReentrantLock lock = locks[Math.floorMod(stripe.getAndIncrement(), STRIPES)];
        lock.lockInterruptibly();
        try {
            Thread.sleep(ms);
        } finally {
            lock.unlock();
        }
        return new PinResponse("reentrantlock", ms, Thread.currentThread().isVirtual());
    }

    /**
     * Context propagation: the request id as seen on the request thread, on a naively started executor thread (the
     * {@link ThreadLocal} does not follow, so it prints {@code none}) and on a thread that ran a task captured with
     * {@link RequestContext#wrapSupplier}. Both a platform pool and a virtual-thread-per-task executor are shown.
     */
    @GetMapping("/lab/context")
    public ContextResponse context() throws Exception {
        String requestThread = RequestContext.currentRequestId();
        return new ContextResponse(
                requestThread,
                await(CompletableFuture.supplyAsync(RequestContext::currentRequestId, platformPool)),
                await(CompletableFuture.supplyAsync(RequestContext.wrapSupplier(RequestContext::currentRequestId), platformPool)),
                await(CompletableFuture.supplyAsync(RequestContext::currentRequestId, virtualPool)),
                await(CompletableFuture.supplyAsync(RequestContext.wrapSupplier(RequestContext::currentRequestId), virtualPool)));
    }

    private static String await(CompletableFuture<String> future) throws Exception {
        try {
            return future.get(2, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new ApiException(504, "deadline_exceeded", "helper thread did not answer in time");
        }
    }

    private static void checkMs(int ms) {
        if (ms < 1 || ms > MAX_MS) {
            throw new ApiException(400, "invalid_request", "ms must be 1.." + MAX_MS);
        }
    }

    private static ThreadFactory daemonFactory(String prefix) {
        AtomicInteger counter = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
