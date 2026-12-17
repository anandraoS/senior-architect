import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.LongSupplier;

/** Consecutive failures open the circuit. Exactly one caller probes after cooldown. */
public final class CustomCircuitBreaker {
    public enum State { CLOSED, OPEN, HALF_OPEN }
    private final int threshold;
    private final long cooldown;
    private final LongSupplier clock;
    private State state = State.CLOSED;
    private int failures;
    private long opened, generation;

    public CustomCircuitBreaker(int threshold, Duration delay) {
        this(threshold, delay, System::nanoTime);
    }

    CustomCircuitBreaker(int threshold, Duration delay, LongSupplier clock) {
        cooldown = delay.toNanos();
        if (threshold < 1 || cooldown <= 0) throw new IllegalArgumentException("Positive limits required");
        this.threshold = threshold;
        this.clock = Objects.requireNonNull(clock);
    }

    public synchronized State state() { return state; }

    private synchronized long admit() {
        if (state == State.CLOSED) return generation;
        if (state == State.HALF_OPEN || clock.getAsLong() - opened < cooldown)
            throw new RejectedExecutionException("Circuit unavailable");
        state = State.HALF_OPEN;
        return generation;
    }

    private synchronized void finish(long ticket, boolean success) {
        if (ticket != generation) return; // Ignore calls from before the most recent trip.
        if (success) {
            failures = 0;
            state = State.CLOSED;
        } else if (state == State.HALF_OPEN || ++failures >= threshold) {
            state = State.OPEN;
            opened = clock.getAsLong();
            generation++;
        }
    }

    public <T> T call(Callable<T> action) throws Exception {
        Objects.requireNonNull(action);
        long ticket = admit();
        boolean success = false;
        try {
            T value = action.call();
            success = true;
            return value;
        } finally {
            finish(ticket, success);
        }
    }
}
