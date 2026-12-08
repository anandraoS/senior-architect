package com.senior.fulfilment;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.ordertown.contract.ShipmentContract;

/**
 * Runs the shared black-box shipment contract against the service started on a random port with the lab on. It adds no test
 * of its own: the same suite is what the monolith's remote client relies on, so it lives in the shared contract folder.
 * UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"fulfilment.lab.enabled=true"})
class ServiceContractTest extends ShipmentContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }
}
