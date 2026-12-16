import java.sql.*;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bounded PostgreSQL pool. Supply fresh auto-commit connections with prepareThreshold=0. */
public final class CustomConnectionPool implements AutoCloseable {
    @FunctionalInterface
    public interface Factory { Connection open() throws SQLException; }

    public final class Lease implements AutoCloseable {
        private final Connection connection;
        private final AtomicBoolean returned = new AtomicBoolean();

        private Lease(Connection connection) { this.connection = connection; }
        public Connection connection() {
            if (returned.get()) throw new IllegalStateException("Lease already returned");
            return connection;
        }
        public void close() throws SQLException {
            if (!returned.compareAndSet(false, true)) return;
            try {
                if (!connection.isClosed()) {
                    if (!connection.getAutoCommit()) {
                        connection.rollback();
                        connection.setAutoCommit(true);
                    }
                    connection.setReadOnly(false);
                    try (Statement s = connection.createStatement()) {
                        s.setQueryTimeout(3);
                        s.execute("DISCARD ALL");
                    }
                    connection.clearWarnings();
                    synchronized (CustomConnectionPool.this) {
                        if (!closed) {
                            idle.addLast(connection);
                            CustomConnectionPool.this.notifyAll();
                            return;
                        }
                    }
                }
            } catch (SQLException | RuntimeException failure) {
                try { discard(connection); }
                catch (SQLException cleanup) { failure.addSuppressed(cleanup); }
                throw failure;
            }
            discard(connection);
        }
    }

    private final Factory factory;
    private final int limit;
    private final CustomLinkedList<Connection> idle = new CustomLinkedList<>();
    private int allocated;
    private boolean closed;

    public CustomConnectionPool(int limit, Factory factory) {
        if (limit < 1) throw new IllegalArgumentException("Positive limit required");
        this.limit = limit;
        this.factory = Objects.requireNonNull(factory);
    }

    private synchronized void releaseSlot() {
        allocated--;
        notifyAll();
    }

    private void discard(Connection c) throws SQLException {
        try { c.close(); }
        finally { releaseSlot(); }
    }

    /** Timeout bounds waiting for a slot. The driver controls network timeouts. */
    public Lease borrow(long timeoutMillis) throws SQLException, InterruptedException {
        if (timeoutMillis < 0) throw new IllegalArgumentException("Negative wait");
        long budget = TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        long start = System.nanoTime();
        while (true) {
            Connection c;
            synchronized (this) {
                while (!closed && idle.size() == 0 && allocated == limit) {
                    long left = budget - (System.nanoTime() - start);
                    if (left <= 0) throw new SQLTimeoutException("Pool exhausted");
                    TimeUnit.NANOSECONDS.timedWait(this, left);
                }
                if (closed) throw new SQLException("Pool closed");
                if (idle.size() == 0) {
                    allocated++; // Reserve capacity before releasing the lock for network I/O.
                    c = null;
                } else c = idle.removeFirst();
            }
            if (c == null) {
                try { c = Objects.requireNonNull(factory.open()); }
                catch (SQLException | RuntimeException ex) { releaseSlot(); throw ex; }
            } else {
                boolean valid;
                try { valid = c.isValid(2); }
                catch (SQLException ex) { valid = false; }
                if (!valid) { discard(c); continue; }
            }
            synchronized (this) {
                if (!closed) return new Lease(c);
            }
            discard(c);
            throw new SQLException("Pool closed");
        }
    }

    public void close() throws SQLException {
        synchronized (this) { closed = true; notifyAll(); }
        SQLException failure = null;
        while (true) {
            Connection c;
            synchronized (this) {
                if (idle.size() == 0) break;
                c = idle.removeFirst();
            }
            try { discard(c); }
            catch (SQLException e) {
                if (failure == null) failure = e;
                else failure.addSuppressed(e);
            }
        }
        if (failure != null) throw failure;
    }
}
