package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingStub;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Waits;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Deadlines and cancellation over gRPC (brief 3.4 and 3.5, S04-06) against a courier that needs 2 to 3 seconds: the client
 * deadline ends the call, the server default deadline applies when the client sets none, and a cancelled call is cancelled
 * towards the courier too, which the courier observes as an aborted request (C-09, C-10, C-11, all UNVERIFIED). The late
 * abort needs the courier to write its answer, so the abort checks poll (bounded to 3 seconds). Shared application context.
 */
@Timeout(120)
class GrpcDeadlineAndCancelTest extends AbstractMvcTest {

    private static EtaRequest etaRequest() {
        return EtaRequest.newBuilder().setParcelId("PP-000050").build();
    }

    @Test
    void aClientDeadlineEndsTheCallWithDeadlineExceeded() {
        // Proves: a blocking GetEta with a 300 ms deadline against a 2000 ms courier ends with DEADLINE_EXCEEDED within 1000 ms.
        FAKE.delayMs(2000);
        ParcelTrackingBlockingStub stub = blockingStub().withDeadlineAfter(300, TimeUnit.MILLISECONDS);
        long start = System.nanoTime();
        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest()));
        long elapsed = Waits.elapsedMs(start);
        assertEquals(Status.Code.DEADLINE_EXCEEDED, failure.getStatus().getCode(), failure.toString());
        assertTrue(elapsed < 1000, "the call must end near its 300 ms deadline, took " + elapsed + " ms");
    }

    @Test
    void theClientDeadlineAlsoCancelsTheCourierCall() {
        // Proves: brief 3.4 and 3.5: when the client deadline passes, the in-flight courier call is ended and the courier sees
        // an aborted request (its write fails once it wakes up after 2000 ms). The courier timeout is the remaining budget
        // minus the 50 ms reserve, so the budget timeout of the courier call (counted as courier.timeouts) normally fires a
        // little BEFORE the context deadline cancels the call (counted as courier.cancelled); either one counts as the end
        // of the courier call, and the HttpClient closes the exchange in both cases.
        FAKE.delayMs(2000);
        ParcelTrackingBlockingStub stub = blockingStub().withDeadlineAfter(300, TimeUnit.MILLISECONDS);
        assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest()));

        // Waiting for an asynchronous effect: the server learns about the expired deadline after the client did.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.cancelled") + flatInt("courier.timeouts") >= 1,
                () -> "neither courier.timeouts nor courier.cancelled moved: " + flatStats());
        Waits.until(Duration.ofSeconds(3), () -> FAKE.aborted() >= 1,
                () -> "the courier never saw an aborted request (requests=" + FAKE.requests() + ", completed=" + FAKE.completed() + ")");
    }

    @Test
    void aCancelledCallIsObservedAsCancelledAndReachesTheCourier() throws InterruptedException {
        // Proves: S04-06: the client cancels an async GetEta after the courier received it: the client observes CANCELLED,
        // courier.cancelled >= 1 and the courier's aborted >= 1 (bounded polls of at most 3 s each).
        FAKE.delayMs(2000);
        ParcelTrackingStub stub = asyncStub();
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<Status> observed = new AtomicReference<>();
        StreamObserver<EtaReply> observer = new StreamObserver<>() {
            @Override
            public void onNext(EtaReply value) {
                observed.compareAndSet(null, Status.OK);
            }

            @Override
            public void onError(Throwable t) {
                observed.compareAndSet(null, Status.fromThrowable(t));
                finished.countDown();
            }

            @Override
            public void onCompleted() {
                observed.compareAndSet(null, Status.OK);
                finished.countDown();
            }
        };

        Context.CancellableContext cancellable = Context.current().withCancellation();
        cancellable.run(() -> stub.getEta(etaRequest(), observer));

        // Cancel only after the courier really holds the request (about 200 ms in practice): an asynchronous effect.
        Waits.until(Duration.ofSeconds(3), () -> FAKE.requests() >= 1, () -> "the call never reached the courier");
        cancellable.cancel(null);

        assertTrue(finished.await(3, TimeUnit.SECONDS), "the client must observe the end of the call");
        assertNotNull(observed.get());
        assertEquals(Status.Code.CANCELLED, observed.get().getCode(), observed.get().toString());

        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.cancelled") >= 1,
                () -> "courier.cancelled stayed 0: " + flatStats());
        Waits.until(Duration.ofSeconds(3), () -> FAKE.aborted() >= 1,
                () -> "the courier never saw an aborted request (requests=" + FAKE.requests() + ", completed=" + FAKE.completed() + ")");
    }

    @Test
    void withoutAClientDeadlineTheServerDefaultOfOneSecondApplies() {
        // Proves: brief 3.2: no client deadline means the server default budget (1000 ms): a 3000 ms courier ends with
        // DEADLINE_EXCEEDED (trailer deadline_exceeded) after about one second, never after three.
        FAKE.delayMs(3000);
        ParcelTrackingBlockingStub stub = blockingStub();
        long start = System.nanoTime();
        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest()));
        long elapsed = Waits.elapsedMs(start);
        assertEquals(Status.Code.DEADLINE_EXCEEDED, failure.getStatus().getCode(), failure.toString());
        assertEquals("deadline_exceeded", errorCode(failure));
        assertTrue(elapsed < 1500, "the default budget is 1000 ms, took " + elapsed + " ms");
        assertTrue(elapsed >= 500, "the call must really wait for the courier first, took " + elapsed + " ms");
    }
}
