package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.WebhookEmitter;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * The four in-process vendor simulations behind one object (the adaptees of the Adapter pattern), plus the single
 * daemon scheduler that UpiNet uses to deliver its asynchronous confirmations.
 *
 * <p>This package must not import {@code core}, {@code api} or {@code legacy}: the vendors know nothing of the
 * gateway. The only outward seam is {@link WebhookEmitter}.</p>
 */
@Component
public final class VendorSimulators {

    private final ScheduledThreadPoolExecutor scheduler;
    private final CardCoClient cardCo = new CardCoClient();
    private final WalletlyApi walletly = new WalletlyApi();
    private final ZenPayClient zenPay = new ZenPayClient();
    private final UpiNetGateway upiNet;

    public VendorSimulators(WebhookEmitter emitter) {
        Objects.requireNonNull(emitter, "emitter");
        // One daemon thread: confirmations are ordered by due time and the JVM can always exit.
        this.scheduler = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, "payplay-upinet-scheduler");
            thread.setDaemon(true);
            return thread;
        });
        this.scheduler.setRemoveOnCancelPolicy(true);
        this.upiNet = new UpiNetGateway(scheduler, emitter);
    }

    public CardCoClient cardCo() {
        return cardCo;
    }

    public UpiNetGateway upiNet() {
        return upiNet;
    }

    public WalletlyApi walletly() {
        return walletly;
    }

    public ZenPayClient zenPay() {
        return zenPay;
    }

    /** Snapshots ascending by vendor name: cardco, upinet, walletly, zenpay. */
    public List<VendorSnapshot> snapshots() {
        return List.of(cardCo.snapshot(), upiNet.snapshot(), walletly.snapshot(), zenPay.snapshot());
    }

    /**
     * Switches one vendor's mode.
     *
     * @throws IllegalArgumentException for an unknown vendor name or a negative delay
     */
    public void setMode(String vendor, VendorMode mode, long delayMs) {
        Objects.requireNonNull(mode, "mode");
        controlOf(vendor).set(mode, delayMs);
    }

    /** Clears every ledger, every mode and every scheduled confirmation. */
    public void resetAll() {
        cardCo.reset();
        upiNet.reset();
        walletly.reset();
        zenPay.reset();
        cardCo.control().reset();
        upiNet.control().reset();
        walletly.control().reset();
        zenPay.control().reset();
    }

    /** Stops the scheduler (pending confirmations are dropped). Idempotent. */
    @PreDestroy
    public void close() {
        scheduler.shutdownNow();
        try {
            scheduler.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    boolean schedulerTerminated() {
        return scheduler.isTerminated();
    }

    private VendorControl controlOf(String vendor) {
        if (vendor == null) {
            throw new IllegalArgumentException("unknown vendor");
        }
        return switch (vendor) {
            case CardCoClient.NAME -> cardCo.control();
            case UpiNetGateway.NAME -> upiNet.control();
            case WalletlyApi.NAME -> walletly.control();
            case ZenPayClient.NAME -> zenPay.control();
            default -> throw new IllegalArgumentException("unknown vendor");
        };
    }
}
