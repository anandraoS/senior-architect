import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.Random;
import java.util.TreeMap;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

final class AdvancedChecks {
    private static void check(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    @FunctionalInterface private interface Action { void run() throws Exception; }
    private static void expect(Class<? extends Exception> type, Action action) throws Exception {
        try { action.run(); }
        catch (Exception e) {
            if (type.isInstance(e)) return;
            throw e;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void concurrentMap() throws Exception {
        var map = new CustomConcurrentHashMap<Integer,Integer>(7);
        var winners = new AtomicInteger();
        var gate = new CyclicBarrier(8);
        try (var pool = new CustomThreadPool(8, 8)) {
            Future<?>[] jobs = new Future<?>[8];
            for (int i = 0; i < jobs.length; i++) {
                int worker = i;
                jobs[i] = pool.submit(() -> {
                    gate.await(5, TimeUnit.SECONDS);
                    if (map.putIfAbsent(-1, 0) == null) winners.incrementAndGet();
                    for (int j = 0; j < 1000; j++) {
                        map.put(worker * 1000 + j, j);
                        int old;
                        do { old = map.get(-1); } while (!map.replace(-1, old, old + 1));
                    }
                    return null;
                });
            }
            for (var job : jobs) job.get(10, TimeUnit.SECONDS);
        }
        check(1, winners.get());
        check(8001, map.size());
        check(8000, map.remove(-1));
        for (int n = 0; n < 8000; n++) check(n % 1000, map.get(n));
        System.out.println("10 Concurrent map: one insertion winner, 8,000 atomic updates");
    }

    private static void sortedMap() {
        var actual = new CustomTreeMap<Integer,Integer>();
        var reference = new TreeMap<Integer,Integer>();
        var random = new Random(73);
        for (int i = 0; i < 10000; i++) {
            int key = i < 500 ? i : random.nextInt(1000);
            if (i < 500 || random.nextBoolean()) check(reference.put(key, i), actual.put(key, i));
            else check(reference.remove(key), actual.remove(key));
            check(reference.size(), actual.size());
            check(reference.floorKey(key), actual.floorKey(key));
            check(reference.get(key), actual.get(key));
            actual.checkBalance();
        }
        for (int i = 0; i < 1000; i++) check(reference.remove(i), actual.remove(i));
        check(0, actual.size());
        System.out.println("11 Tree map: 10,000 comparisons with AVL balance checks");
    }

    private static void threadPool() throws Exception {
        var pool = new CustomThreadPool(1, 1);
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        Future<Integer> queued;
        try (pool) {
            var failed = pool.submit(() -> {
                started.countDown();
                if (!release.await(5, TimeUnit.SECONDS)) throw new TimeoutException();
                throw new IllegalArgumentException("Task failure");
            });
            check(true, started.await(5, TimeUnit.SECONDS));
            queued = pool.submit(() -> 42);
            try { expect(RejectedExecutionException.class, () -> pool.submit(() -> 3)); }
            finally { release.countDown(); }
            pool.shutdown();
            expect(RejectedExecutionException.class, () -> pool.submit(() -> 4));
            expect(ExecutionException.class, () -> failed.get(5, TimeUnit.SECONDS));
        }
        check(42, queued.get(1, TimeUnit.SECONDS));
        System.out.println("12 Thread pool: backlog rejection, task failure and graceful drain");
    }

    private static String query(Connection c, String sql) throws SQLException {
        try (var statement = c.createStatement(); var result = statement.executeQuery(sql)) {
            if (!result.next()) throw new SQLException("Missing result");
            return result.getString(1);
        }
    }

    private static void database() throws Exception {
        String password = Files.readString(Path.of("../week-02/.run/db-app-password")).strip();
        String url = "jdbc:postgresql://127.0.0.1:20202/phonerush?connectTimeout=3&socketTimeout=5&prepareThreshold=0";
        var attempts = new AtomicInteger();
        var pool = new CustomConnectionPool(1, () -> {
            if (attempts.incrementAndGet() == 1) throw new SQLException("Injected factory failure");
            return DriverManager.getConnection(url, "phonerush_app", password);
        });
        try (pool) {
            expect(SQLException.class, () -> pool.borrow(0));
            var first = pool.borrow(1000);
            String pid, transaction, originalTimeout;
            try (first) {
                var c = first.connection();
                pid = query(c, "select pg_backend_pid()");
                expect(SQLTimeoutException.class, () -> pool.borrow(25));
                originalTimeout = query(c, "show statement_timeout");
                query(c, "select set_config('statement_timeout','17s',false)");
                c.setAutoCommit(false);
                transaction = query(c, "select pg_current_xact_id()");
            }
            first.close();
            expect(IllegalStateException.class, first::connection);
            try (var lease = pool.borrow(500)) {
                var c = lease.connection();
                check(pid, query(c, "select pg_backend_pid()"));
                check(true, c.getAutoCommit());
                check("aborted", query(c, "select pg_xact_status('" + transaction + "'::xid8)"));
                check(originalTimeout, query(c, "show statement_timeout"));
                c.close(); // Simulate a borrower losing the physical connection.
            }
            try (var lease = pool.borrow(500)) {
                check("42", query(lease.connection(), "select 6*7"));
                check(3, attempts.get());
            }
        }
        expect(SQLException.class, () -> pool.borrow(0));
        var closing = new CustomConnectionPool(1, () ->
                DriverManager.getConnection(url, "phonerush_app", password));
        Connection physical;
        try (closing; var held = closing.borrow(500)) {
            var waiting = new FutureTask<>(() -> closing.borrow(5000));
            Thread.startVirtualThread(waiting);
            expect(TimeoutException.class, () -> waiting.get(50, TimeUnit.MILLISECONDS));
            closing.close();
            try {
                waiting.get(2, TimeUnit.SECONDS);
                throw new AssertionError("Closed pool gave out a connection");
            } catch (ExecutionException ex) {
                check(SQLException.class, ex.getCause().getClass());
            }
            physical = held.connection();
            check("1", query(physical, "select 1"));
        }
        check(true, physical.isClosed());
        System.out.println("13 PostgreSQL: timeout, reuse, rollback, session reset and replacement");
    }

    private static void rateLimiter() throws Exception {
        var clock = new AtomicLong();
        var limiter = new CustomRateLimiter(2, 4, clock::get);
        check(true, limiter.tryAcquire());
        check(true, limiter.tryAcquire());
        check(false, limiter.tryAcquire());
        clock.set(249_999_999L);
        check(false, limiter.tryAcquire());
        clock.incrementAndGet();
        check(true, limiter.tryAcquire());
        clock.set(Long.MAX_VALUE);
        var accepted = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 100; i++)
                executor.execute(() -> { if (limiter.tryAcquire()) accepted.incrementAndGet(); });
        }
        check(2, accepted.get());
        System.out.println("14 Token bucket: refill boundary and 2 permits for 100 callers");
    }

    private static void queue() throws Exception {
        var queue = new CustomBlockingQueue<Integer>(3);
        try (var pool = new CustomThreadPool(2, 2)) {
            var producer = pool.submit(() -> {
                try { for (int i = 0; i < 10000; i++) queue.put(i); }
                finally { queue.close(); }
                return true;
            });
            var consumer = pool.submit(() -> {
                for (int i = 0; i < 10000; i++) check(i, queue.take());
                return queue.take();
            });
            try {
                check(true, producer.get(10, TimeUnit.SECONDS));
                check(null, consumer.get(10, TimeUnit.SECONDS));
            } finally { queue.close(); }
        }
        expect(IllegalStateException.class, () -> queue.put(1));
        var full = new CustomBlockingQueue<Integer>(1);
        full.put(1);
        check(false, full.offer(2));
        var waiting = new FutureTask<>(() -> { full.put(2); return true; });
        Thread.startVirtualThread(waiting);
        expect(TimeoutException.class, () -> waiting.get(25, TimeUnit.MILLISECONDS));
        full.close();
        expect(ExecutionException.class, () -> waiting.get(2, TimeUnit.SECONDS));
        check(1, full.take());
        check(null, full.take());
        System.out.println("15 Blocking queue: 10,000 FIFO transfers and blocked producer shutdown");
    }

    static void run(int id) throws Exception {
        switch (id) {
            case 10 -> concurrentMap();
            case 11 -> sortedMap();
            case 12 -> threadPool();
            case 13 -> database();
            case 14 -> rateLimiter();
            case 15 -> queue();
            default -> throw new IllegalArgumentException("Choose 1 through 15");
        }
    }
}
