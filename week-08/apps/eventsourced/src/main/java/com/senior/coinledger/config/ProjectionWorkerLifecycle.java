package com.senior.coinledger.config;

import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import com.senior.coinledger.application.ProjectionWorker;

/**
 * Composition root (config): starts and stops the projection worker with the application context. The thread is NEVER started in
 * a constructor (a half-built object must not run a thread) and only in mode {@code coinledger.projection.mode=auto}; in
 * {@code manual} mode no thread exists and only the lab step endpoint projects. On shutdown the worker is interrupted and joined
 * with a bounded wait (see {@code ProjectionWorker.stop}), so a test context that closes never leaves a thread behind.
 *
 * <p>The phase is the default (last to start, first to stop): the web server is already answering when the projector starts, and
 * the projector is gone before the stores are released.
 */
@Component
public class ProjectionWorkerLifecycle implements SmartLifecycle {

    private final ProjectionWorker worker;
    private final CoinLedgerProperties props;
    private volatile boolean started;

    /**
     * Creates the lifecycle bean.
     *
     * @param worker the projection worker
     * @param props  the bound properties (the projection mode)
     */
    public ProjectionWorkerLifecycle(ProjectionWorker worker, CoinLedgerProperties props) {
        this.worker = worker;
        this.props = props;
    }

    @Override
    public void start() {
        if ("auto".equals(props.projectionMode())) {
            worker.start();
            started = true;
        }
    }

    @Override
    public void stop() {
        if (started) {
            worker.stop();
            started = false;
        }
    }

    @Override
    public boolean isRunning() {
        return started;
    }
}
