import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public final class SystemsChecks {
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

    private static void breaker() throws Exception {
        var clock = new AtomicLong();
        var breaker = new CustomCircuitBreaker(2, Duration.ofSeconds(1), clock::get);
        Callable<Integer> failed = () -> { throw new TimeoutException(); };
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var pool = new CustomThreadPool(1, 2)) {
            var old = pool.submit(() -> breaker.call(() -> {
                started.countDown();
                return release.await(5, TimeUnit.SECONDS);
            }));
            check(true, started.await(5, TimeUnit.SECONDS));
            expect(TimeoutException.class, () -> breaker.call(failed));
            check(CustomCircuitBreaker.State.CLOSED, breaker.state());
            expect(TimeoutException.class, () -> breaker.call(failed));
            release.countDown();
            check(true, old.get(5, TimeUnit.SECONDS));
            check(CustomCircuitBreaker.State.OPEN, breaker.state());
            expect(RejectedExecutionException.class, () -> breaker.call(() -> 7));
            clock.addAndGet(1_000_000_000L);
            expect(TimeoutException.class, () -> breaker.call(failed));
            check(CustomCircuitBreaker.State.OPEN, breaker.state());
            clock.addAndGet(1_000_000_000L);
            var probeStarted = new CountDownLatch(1);
            var finish = new CountDownLatch(1);
            var probe = pool.submit(() -> breaker.call(() -> {
                probeStarted.countDown();
                return finish.await(5, TimeUnit.SECONDS);
            }));
            check(true, probeStarted.await(5, TimeUnit.SECONDS));
            check(CustomCircuitBreaker.State.HALF_OPEN, breaker.state());
            expect(RejectedExecutionException.class, () -> breaker.call(() -> 7));
            finish.countDown();
            check(true, probe.get(5, TimeUnit.SECONDS));
            check(CustomCircuitBreaker.State.CLOSED, breaker.state());
        }
        System.out.println("16 Circuit breaker: stale result ignored, failed probe reopened, single retry restored service");
    }

    private static void balance() throws Exception {
        var lb = new CustomLoadBalancer();
        lb.add("east", 3);
        lb.add("west", 1);
        expect(IllegalArgumentException.class, () -> lb.add("east", 2));
        int east = 0;
        for (int i = 0; i < 400; i++) if (lb.next().equals("east")) east++;
        check(300, east);
        lb.healthy("east", false);
        for (int i = 0; i < 10; i++) check("west", lb.next());
        lb.healthy("west", false);
        expect(NoSuchElementException.class, lb::next);
        lb.healthy("east", true);
        check("east", lb.next());
        System.out.println("17 Load balancer: 300 east / 100 west, unhealthy destinations skipped, recovery routed");
    }

    private static CustomDistributedLock acquire(long key) throws Exception {
        String password = Files.readString(Path.of("../week-02/.run/db-app-password")).strip();
        return CustomDistributedLock.tryAcquire(() -> DriverManager.getConnection(
                "jdbc:postgresql://127.0.0.1:20202/phonerush?connectTimeout=3&socketTimeout=5",
                "phonerush_app", password), key);
    }

    /** A separate JVM uses its own JDBC session. The password never travels in arguments. */
    public static void main(String[] args) throws Exception {
        try (var lock = acquire(Long.parseLong(args[0]))) {
            System.out.println(lock == null ? "busy" : "acquired");
        }
    }

    private static String contender(long key) throws Exception {
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), "SystemsChecks", Long.toString(key))
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            if (!process.waitFor(15, TimeUnit.SECONDS)) throw new TimeoutException("Contender JVM");
            check(0, process.exitValue());
            return process.inputReader().readLine();
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    private static void lock() throws Exception {
        long key = ThreadLocalRandom.current().nextLong();
        try (var owner = acquire(key)) {
            Objects.requireNonNull(owner);
            check("busy", contender(key));
            check("acquired", contender(key ^ 1));
        }
        check("acquired", contender(key));
        System.out.println("18 PostgreSQL lock: second JVM blocked from same key, independent key free, reacquired after release");
    }

    private static void timer() throws Exception {
        var timer = new CustomTaskScheduler();
        Future<Integer> pending;
        try (timer) {
            pending = timer.schedule(Duration.ofMinutes(5), () -> 99);
            var cancelled = timer.schedule(Duration.ofSeconds(20), () -> 1);
            check(true, cancelled.cancel(false));
            expect(CancellationException.class, cancelled::get);
            var failed = timer.schedule(Duration.ZERO, () -> { throw new IllegalStateException(); });
            expect(ExecutionException.class, () -> failed.get(3, TimeUnit.SECONDS));
            long start = System.nanoTime();
            var elapsed = timer.schedule(Duration.ofMillis(25), () -> System.nanoTime() - start);
            check(true, elapsed.get(3, TimeUnit.SECONDS) >= 25_000_000L);
            check(false, pending.isDone());
            expect(IllegalArgumentException.class, () -> timer.schedule(Duration.ofMillis(-1), () -> 0));
        }
        check(true, pending.isCancelled());
        expect(RejectedExecutionException.class, () -> timer.schedule(Duration.ZERO, () -> 0));
        System.out.println("19 Scheduler: earliest deadline first, cancellation, failure isolation and shutdown");
    }

    private static void messages() throws Exception {
        var broker = new CustomMessageQueue();
        String topic = "orders";
        broker.createTopic(topic, 4);
        broker.createTopic("returns", 2);
        var first = broker.publish(topic, "order-1", "created");
        var second = broker.publish(topic, "order-1", "paid");
        int p = first.partition();
        check(p, second.partition());
        check(false, broker.commit("billing", second));
        check(first, broker.poll("billing", topic, p));
        check(first, broker.poll("billing", topic, p));
        check(true, broker.commit("billing", first));
        check(false, broker.commit("billing", first));
        check(second, broker.poll("billing", topic, p));
        check(true, broker.commit("billing", second));
        check(0L, broker.lag("billing", topic));
        check(2L, broker.lag("audit", topic));
        broker.seek("billing", topic, p, 0);
        check(first, broker.poll("billing", topic, p));
        expect(IllegalArgumentException.class, () -> broker.seek("billing", topic, p, 3));
        try (var pool = new CustomThreadPool(4, 4)) {
            Future<?>[] tasks = new Future<?>[4];
            for (int i = 0; i < tasks.length; i++) {
                String key = "order-" + i;
                tasks[i] = pool.submit(() -> {
                    for (int j = 0; j < 2500; j++) broker.publish(topic, key, String.valueOf(j));
                    return null;
                });
            }
            for (var task : tasks) task.get(5, TimeUnit.SECONDS);
        }
        check(10002L, broker.lag("billing", topic));
        for (int partition = 0; partition < 4; partition++) {
            int offset = 0;
            CustomMessageQueue.Message m;
            while ((m = broker.poll("billing", topic, partition)) != null) {
                check(offset++, m.offset());
                check(true, broker.commit("billing", m));
            }
            check(true, offset >= 2500);
        }
        check(0L, broker.lag("billing", topic));
        check(10002L, broker.lag("audit", topic));
        check(0L, broker.lag("billing", "returns"));
        System.out.println("20 Partitioned log: 4 producers, billing lag 10,002 → 0, audit lag 10,002, replay verified");
    }

    private static void ring() throws Exception {
        var ring = new CustomConsistentHash(128);
        expect(NoSuchElementException.class, () -> ring.owner("empty"));
        for (String server : new String[]{"A","B","C"}) check(true, ring.add(server));
        check(false, ring.add("A"));
        String[] before = new String[10000];
        for (int i = 0; i < before.length; i++) before[i] = ring.owner("customer-" + i);
        ring.add("D");
        int moved = 0;
        for (int i = 0; i < before.length; i++) {
            String after = ring.owner("customer-" + i);
            if (!before[i].equals(after)) { check("D", after); moved++; }
        }
        check(true, moved > 0 && moved < before.length);
        check(true, ring.remove("D"));
        for (int i = 0; i < before.length; i++) check(before[i], ring.owner("customer-" + i));
        System.out.println("21 Consistent hashing: " + moved + "/10000 keys moved to D, all restored after removal");
    }

    static void run(int id) throws Exception {
        switch (id) {
            case 16 -> breaker();
            case 17 -> balance();
            case 18 -> lock();
            case 19 -> timer();
            case 20 -> messages();
            case 21 -> ring();
            default -> throw new IllegalArgumentException("Choose 1 through 21");
        }
    }
}
