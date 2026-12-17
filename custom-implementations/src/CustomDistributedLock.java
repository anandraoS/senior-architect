import java.sql.*;
import java.util.Objects;

/** A dedicated PostgreSQL transaction owns each lock. Close the handle to release it. */
public final class CustomDistributedLock implements AutoCloseable {
    private final Connection owner;
    private CustomDistributedLock(Connection owner) { this.owner = owner; }

    /** Factory must open a fresh physical session. Returns null on contention. */
    public static CustomDistributedLock tryAcquire(CustomConnectionPool.Factory factory, long key)
            throws SQLException {
        Connection c = Objects.requireNonNull(factory.open());
        try {
            c.setAutoCommit(false);
            boolean obtained;
            try (var s = c.prepareStatement("select pg_try_advisory_xact_lock(?)")) {
                s.setQueryTimeout(3);
                s.setLong(1, key);
                try (var result = s.executeQuery()) {
                    obtained = result.next() && result.getBoolean(1);
                }
            }
            if (obtained) return new CustomDistributedLock(c);
            c.rollback();
        } catch (SQLException | RuntimeException error) {
            try { c.close(); } catch (SQLException failure) { error.addSuppressed(failure); }
            throw error;
        }
        c.close();
        return null;
    }

    @Override public synchronized void close() throws SQLException {
        if (owner.isClosed()) return;
        try (owner) { owner.rollback(); }
    }
}
