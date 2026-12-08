package com.senior.phonerush.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.senior.phonerush.api.ApiException;

/**
 * Runs tasks on separate threads and releases them at the same moment through a latch (a deterministic start barrier, no
 * sleeps). Every task gets its own thread, so none of them waits for a pool slot.
 */
public final class Concurrent {

    private static final long LIMIT_SECONDS = 60;

    /** Result or failure of one task. */
    public record Outcome<T>(T value, Throwable error) {

        public boolean ok() {
            return error == null;
        }

        /** The {@link ApiException} code, or null when the task succeeded or failed differently. */
        public String apiCode() {
            return error instanceof ApiException e ? e.code() : null;
        }

        /** The {@link ApiException} HTTP status, or -1. */
        public int apiStatus() {
            return error instanceof ApiException e ? e.status() : -1;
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
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            throw new AssertionError("concurrent tasks did not finish: " + e, e);
        } finally {
            pool.shutdownNow();
        }
    }
}
