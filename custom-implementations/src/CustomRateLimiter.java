import java.util.Objects;
import java.util.function.LongSupplier;

/** Token bucket storing billionths of a token to preserve partial refills. */
public final class CustomRateLimiter {
    private static final long UNIT = 1_000_000_000L;
    private final long maximum;
    private final int perSecond;
    private final LongSupplier clock;
    private long credit, last;

    public CustomRateLimiter(int burst, int perSecond) {
        this(burst, perSecond, System::nanoTime);
    }

    CustomRateLimiter(int burst, int perSecond, LongSupplier clock) {
        if (burst < 1 || perSecond < 1) throw new IllegalArgumentException("Positive limits required");
        this.clock = Objects.requireNonNull(clock);
        this.perSecond = perSecond;
        maximum = credit = burst * UNIT;
        last = clock.getAsLong();
    }

    public synchronized boolean tryAcquire() {
        long now = clock.getAsLong();
        long elapsed = now - last;
        if (elapsed > 0) {
            long room = maximum - credit;
            credit = elapsed > room / perSecond ? maximum : credit + elapsed * perSecond;
            last = now;
        }
        if (credit < UNIT) return false;
        credit -= UNIT;
        return true;
    }
}
