import java.util.Objects;
import java.util.concurrent.*;

/** Fixed workers, bounded backlog, fail-fast admission and graceful shutdown. */
public final class CustomThreadPool implements AutoCloseable {
    private final CustomBlockingQueue<FutureTask<?>> tasks;
    private final Thread[] workers;

    public CustomThreadPool(int threads, int backlog) {
        if (threads < 1) throw new IllegalArgumentException("Positive worker count required");
        tasks = new CustomBlockingQueue<>(backlog);
        workers = new Thread[threads];
        for (int i = 0; i < threads; i++)
            workers[i] = Thread.ofPlatform().name("custom-worker-" + i).start(this::work);
    }

    private void work() {
        while (true) {
            try {
                var task = tasks.take();
                if (task == null) return;
                task.run();
            } catch (InterruptedException ignored) {
                // A cancelled task may interrupt its worker. Queue closure ends the loop.
            } finally {
                Thread.interrupted();
            }
        }
    }

    public <V> Future<V> submit(Callable<V> work) {
        var task = new FutureTask<>(Objects.requireNonNull(work));
        if (!tasks.offer(task)) throw new RejectedExecutionException("Backlog full or pool closed");
        return task;
    }

    public void shutdown() { tasks.close(); }

    public void close() {
        for (var worker : workers)
            if (worker == Thread.currentThread())
                throw new IllegalStateException("Use shutdown from a worker");
        shutdown();
        boolean interrupted = false;
        for (var worker : workers) {
            while (worker.isAlive()) {
                try { worker.join(); }
                catch (InterruptedException e) { interrupted = true; }
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }
}
