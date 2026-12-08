package com.senior.ordertown.platform.bus;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.Resettable;

/**
 * Composition root (bus): the in-process, synchronous event bus behind the shared-kernel port {@link EventPublisher}.
 *
 * <ul>
 *   <li><b>Envelope.</b> {@link #publish} assigns {@code EVT-000001}.. and the clock time (seconds), appends the envelope to
 *       the {@link EventLog} and ENQUEUES it.</li>
 *   <li><b>FIFO, one loop.</b> If no dispatch loop is running, the calling thread drains the queue; an event published by a
 *       handler during the loop is only enqueued and is delivered after the current event finished, in order. All of it runs
 *       under one bus-wide {@link ReentrantLock}: two requests never interleave deliveries, and a re-entrant publish by the
 *       thread that holds the lock cannot deadlock.</li>
 *   <li><b>Isolation.</b> Every delivery is wrapped: an exception from a subscriber, or the failure injected by the
 *       {@link FailureSwitch} (thrown BEFORE the subscriber runs), is caught and recorded {@code FAILED} with the exception
 *       class name only. It never reaches the publisher or the HTTP client; the other subscribers still receive the event.</li>
 *   <li><b>Redelivery</b> ({@link #redeliver}, {@link #redeliverFailed}) is for the lab: at-least-once delivery is simulated by
 *       hand, which is why every subscriber must be an idempotent consumer. The processed-event sets live in the
 *       subscribers, not here.</li>
 *   <li><b>No constructor cycle.</b> Subscribers depend on {@link EventPublisher} (this bus), so the bus cannot depend on
 *       them in its constructor. It receives a {@link Supplier} of the subscriber list, which the Spring constructor fills
 *       with {@link ObjectProvider#orderedStream()}, and calls it on the FIRST publish. The list is sorted by
 *       {@code name()} (billing, fulfilment, inventory, ordering). The plain constructor makes the bus testable without
 *       Spring.</li>
 * </ul>
 * Known limitations: no outbox, no persistence of undelivered events, every order is serialised by the lock (brief section 11,
 * items 3 and 17).
 */
@Component
public class InProcessEventBus implements EventPublisher, Resettable {

    private final Supplier<List<EventSubscriber>> subscriberSource;
    private final Clock clock;
    private final EventLog log;
    private final FailureSwitch failures;

    private final ReentrantLock lock = new ReentrantLock();
    private final Deque<EventEnvelope> queue = new ArrayDeque<>();
    private List<EventSubscriber> subscribers;
    private boolean draining;
    private long sequence;

    /**
     * Creates the bus for tests and for plain wiring.
     *
     * @param subscriberSource supplies the subscribers; called once, on the first delivery
     * @param clock            the time source
     * @param log              the event log
     * @param failures         the lab failure switch
     */
    public InProcessEventBus(Supplier<List<EventSubscriber>> subscriberSource, Clock clock, EventLog log,
                             FailureSwitch failures) {
        this.subscriberSource = Objects.requireNonNull(subscriberSource, "subscriberSource");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
        this.failures = Objects.requireNonNull(failures, "failures");
    }

    /**
     * Creates the bus for Spring. The provider is not asked for subscribers here (that would be a constructor cycle).
     *
     * @param provider the lazy lookup of every {@link EventSubscriber} bean
     * @param clock    the time source
     * @param log      the event log
     * @param failures the lab failure switch
     */
    @Autowired
    public InProcessEventBus(ObjectProvider<EventSubscriber> provider, Clock clock, EventLog log, FailureSwitch failures) {
        this(() -> provider.orderedStream().toList(), clock, log, failures);
    }

    /**
     * The outcome of {@link #redeliverFailed()}.
     *
     * @param redelivered number of (event, subscriber) deliveries retried
     * @param stillFailing how many of them failed again
     */
    public record RedeliveryResult(int redelivered, int stillFailing) {
    }

    @Override
    public void publish(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        lock.lock();
        boolean outer = enterLoop();
        try {
            EventEnvelope envelope = new EventEnvelope(nextEventId(), clock.instant().truncatedTo(ChronoUnit.SECONDS), event);
            log.append(envelope);
            queue.addLast(envelope);
            if (outer) {
                drain();
            }
        } finally {
            leaveLoop(outer);
            lock.unlock();
        }
    }

    /**
     * Delivers a logged event again to EVERY subscriber (also to those that processed it: they must ignore it).
     *
     * @param eventId the event id
     * @return the number of subscribers the event was delivered to (successfully or not)
     * @throws DomainException {@code NOT_FOUND event_not_found} when the event is unknown or no longer in the log
     */
    public int redeliver(String eventId) {
        lock.lock();
        boolean outer = enterLoop();
        try {
            EventEnvelope envelope = log.findEnvelope(eventId).orElseThrow(
                    () -> new DomainException(ErrorKind.NOT_FOUND, "event_not_found", "no such event in the log"));
            int count = 0;
            for (EventSubscriber subscriber : subscribers()) {
                deliver(subscriber, envelope);
                count++;
            }
            if (outer) {
                drain();
            }
            return count;
        } finally {
            leaveLoop(outer);
            lock.unlock();
        }
    }

    /**
     * Retries every delivery recorded {@code FAILED}, only to the subscriber that failed, in event order (oldest event
     * first). A delivery that now succeeds is recorded {@code DELIVERED}. Events published by the retried handlers are
     * delivered right after each retry.
     *
     * @return how many deliveries were retried and how many failed again
     */
    public RedeliveryResult redeliverFailed() {
        lock.lock();
        boolean outer = enterLoop();
        try {
            Map<String, EventSubscriber> byName = new HashMap<>();
            for (EventSubscriber subscriber : subscribers()) {
                byName.put(subscriber.name(), subscriber);
            }
            int redelivered = 0;
            int stillFailing = 0;
            for (EventLog.Entry entry : log.snapshot()) {
                for (Delivery previous : entry.deliveries()) {
                    EventSubscriber subscriber = byName.get(previous.subscriber());
                    if (!previous.isFailed() || subscriber == null) {
                        continue;
                    }
                    Delivery now = deliver(subscriber, entry.envelope());
                    redelivered++;
                    if (now.isFailed()) {
                        stillFailing++;
                    }
                    if (outer) {
                        drain();
                    }
                }
            }
            return new RedeliveryResult(redelivered, stillFailing);
        } finally {
            leaveLoop(outer);
            lock.unlock();
        }
    }

    /**
     * Runs a computation while holding the bus lock, so no delivery runs meanwhile (used by the lab to read or reset a
     * consistent state). Re-entrant.
     *
     * @param action the computation
     * @param <T>    its result type
     * @return the result
     */
    public <T> T callExclusively(Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Forgets the log, the queue and the failure switch and restarts the id sequence (lab reset). The processed-event sets
     * of the subscribers are reset by the subscribers themselves.
     */
    @Override
    public void reset() {
        lock.lock();
        try {
            queue.clear();
            log.clear();
            failures.reset();
            sequence = 0;
        } finally {
            lock.unlock();
        }
    }

    // ---- internals; every method below runs with the bus lock held by the calling thread ----

    private boolean enterLoop() {
        if (draining) {
            return false;
        }
        draining = true;
        return true;
    }

    private void leaveLoop(boolean outer) {
        if (outer) {
            draining = false;
            queue.clear(); // normally empty; only non-empty when the loop was abandoned by an unexpected Error
        }
    }

    private void drain() {
        EventEnvelope next;
        while ((next = queue.pollFirst()) != null) {
            for (EventSubscriber subscriber : subscribers()) {
                deliver(subscriber, next);
            }
        }
    }

    private Delivery deliver(EventSubscriber subscriber, EventEnvelope envelope) {
        Delivery outcome;
        try {
            failures.failIfArmed(subscriber.name());
            subscriber.on(envelope);
            outcome = Delivery.delivered(subscriber.name());
        } catch (RuntimeException e) {
            outcome = Delivery.failed(subscriber.name(), className(e));
        }
        log.record(envelope.eventId(), outcome);
        return outcome;
    }

    private List<EventSubscriber> subscribers() {
        if (subscribers == null) {
            subscribers = subscriberSource.get().stream()
                    .sorted(Comparator.comparing(EventSubscriber::name))
                    .toList();
        }
        return subscribers;
    }

    private String nextEventId() {
        sequence++;
        return String.format(Locale.ROOT, "EVT-%06d", sequence);
    }

    private static String className(Throwable e) {
        String simple = e.getClass().getSimpleName();
        return simple.isEmpty() ? e.getClass().getName() : simple;
    }
}
