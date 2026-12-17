import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.*;

/** Single-threaded one-shot timer. Jobs execute outside the scheduling monitor. */
public final class CustomTaskScheduler implements AutoCloseable {
    private record Job(long due, long order, FutureTask<?> task) implements Comparable<Job> {
        public int compareTo(Job other) {
            int byTime = Long.compare(due, other.due);
            return byTime != 0 ? byTime : Long.compare(order, other.order);
        }
    }

    private final long origin = System.nanoTime();
    private final CustomMinHeap<Job> pending = new CustomMinHeap<>();
    private final Thread worker;
    private boolean closed;
    private long order;

    public CustomTaskScheduler() {
        worker = Thread.ofPlatform().name("custom-timer").start(this::dispatch);
    }

    private long elapsed() { return System.nanoTime() - origin; }

    public synchronized <T> Future<T> schedule(Duration delay, Callable<T> action) {
        if (closed) throw new RejectedExecutionException("Scheduler closed");
        if (delay.isNegative()) throw new IllegalArgumentException("Negative delay");
        var task = new FutureTask<>(Objects.requireNonNull(action));
        pending.add(new Job(Math.addExact(elapsed(), delay.toNanos()), order++, task));
        notifyAll();
        return task;
    }

    private synchronized Job awaitJob() throws InterruptedException {
        while (!closed) {
            if (pending.size() == 0) { wait(); continue; }
            Job next = pending.peek();
            if (next.task.isCancelled()) { pending.poll(); continue; }
            long remaining = next.due - elapsed();
            if (remaining <= 0) return pending.poll();
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
        }
        return null;
    }

    private void dispatch() {
        while (true) {
            try {
                Job job = awaitJob();
                if (job == null) return;
                job.task.run();
            } catch (InterruptedException ignored) {
                // A cancelled task may interrupt this thread. Recheck the heap.
            } finally {
                Thread.interrupted();
            }
        }
    }

    public void close() {
        synchronized (this) {
            closed = true;
            while (pending.size() > 0) pending.poll().task.cancel(false);
            notifyAll();
        }
        if (Thread.currentThread() == worker) return;
        boolean interrupted = false;
        while (worker.isAlive()) {
            try { worker.join(); }
            catch (InterruptedException ex) { interrupted = true; }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }
}
