package com.senior.pocketbank.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs tasks on separate threads and releases them at the same moment through a latch (a deterministic start barrier, no
 * sleeps). Every task gets its own thread, so none of them waits for a pool slot.
 */
public final class Concurrent {

    private static final long LIMIT_SECONDS = 90;

    /** Result or failure of one task. */
    public record Outcome<T>(T value, Throwable error) {

        public boolean ok() {
            return error == null;
        }
    }

    private Concurrent() {
    }

    /** Starts all tasks, waits until every thread is ready, releases them together and returns the outcomes in task order. */
    public static <T> List<Outcome<T>> runTogether(List<Callable<T>> tasks) {
        int count = tasks.size();
        ExecutorService pool = Executors.newFixedThreadPool(count, runnable -> {
            Thread thread = new Thread(runnable, "concurrent-task");
            thread.setDaemon(true);
            return thread;
        });
        try {
            CountDownLatch ready = new CountDownLatch(count);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Outcome<T>>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit((Callable<Outcome<T>>) () -> {
                    ready.countDown();
                    go.await();
                    try {
                        return new Outcome<>(task.call(), null);
                    } catch (Throwable t) {
                        return new Outcome<>(null, t);
                    }
                }));
            }
            if (!ready.await(LIMIT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("not all " + count + " task threads started within " + LIMIT_SECONDS + " s");
            }
            go.countDown();
            List<Outcome<T>> outcomes = new ArrayList<>();
            for (Future<Outcome<T>> future : futures) {
                outcomes.add(future.get(LIMIT_SECONDS, TimeUnit.SECONDS));
            }
            return outcomes;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting for concurrent tasks", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new AssertionError("concurrent tasks did not finish: " + e, e);
        } finally {
            pool.shutdownNow();
        }
    }

    /** Like {@link #runTogether} but returns the values and fails the test when any task threw. */
    public static <T> List<T> valuesTogether(List<Callable<T>> tasks) {
        List<T> values = new ArrayList<>();
        for (Outcome<T> outcome : runTogether(tasks)) {
            if (!outcome.ok()) {
                throw new AssertionError("a concurrent task failed: " + outcome.error(), outcome.error());
            }
            values.add(outcome.value());
        }
        return values;
    }
}
