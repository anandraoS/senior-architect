package com.senior.coinledger;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.EventSourcingContract;

/**
 * Role: black-box contract test of the EVENT-SOURCED app. It starts the whole application on a random port with the lab
 * on and the projector in {@code auto} mode (a real worker thread polling every 20 ms) and inherits every test of the
 * shared {@link EventSourcingContract}, which itself extends the {@code LedgerContract} that also runs against the CRUD
 * baseline. The suite polls with a bound until the read model has caught up, so it does not depend on the timing of the
 * worker. This context differs from the manual-mode context of {@code EventSourcedBehaviourTest} on purpose: the two
 * projector modes are the two things the lesson shows. UNVERIFIED (C-01): the package of {@code LocalServerPort} in
 * Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "coinledger.lab.enabled=true",
        "coinledger.projection.mode=auto",
        "coinledger.projection.poll-ms=20",
        "coinledger.snapshot.every=5"})
class EventSourcedContractTest extends EventSourcingContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedApplication() {
        return "eventsourced";
    }
}
