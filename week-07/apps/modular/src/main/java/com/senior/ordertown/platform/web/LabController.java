package com.senior.ordertown.platform.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.platform.bus.Delivery;
import com.senior.ordertown.platform.bus.EventLog;
import com.senior.ordertown.platform.bus.FailureSwitch;
import com.senior.ordertown.platform.bus.InProcessEventBus;
import com.senior.ordertown.platform.config.OrderTownProperties;
import com.senior.ordertown.platform.consistency.ConsistencyReport;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Composition root (web): the lab endpoints {@code /lab/**} of brief section 3.1 (reset, failure injection, redelivery, event
 * log, info, consistency). The class exists only when {@code ordertown.lab.enabled=true}; the {@link LabGuardFilter} answers
 * 404 for every lab path when the flag is off and enforces the Host and header guard BEFORE any method here runs. It drives
 * the modules only through their shared-kernel port ({@link Resettable}), the bus and the {@link ConsistencyReport}, never
 * through an internal package.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "ordertown.lab.enabled", havingValue = "true")
public class LabController {

    private static final Pattern EVENT_ID = Pattern.compile("^EVT-[0-9]{6}$");

    private final List<Resettable> resettables;
    private final InProcessEventBus bus;
    private final EventLog eventLog;
    private final FailureSwitch failures;
    private final ConsistencyReport consistency;
    private final OrderTownProperties props;

    /**
     * Creates the controller.
     *
     * @param resettables every {@link Resettable} bean (module stores, stateful subscribers, the bus itself)
     * @param bus         the event bus
     * @param eventLog    the event log
     * @param failures    the failure switch
     * @param consistency the consistency report
     * @param props       the bound properties
     */
    public LabController(List<Resettable> resettables, InProcessEventBus bus, EventLog eventLog, FailureSwitch failures,
                         ConsistencyReport consistency, OrderTownProperties props) {
        this.resettables = List.copyOf(resettables);
        this.bus = bus;
        this.eventLog = eventLog;
        this.failures = failures;
        this.consistency = consistency;
        this.props = props;
    }

    /**
     * Restores the fixture: resets every {@link Resettable} (stores, processed-event sets, sequences, the event log, the
     * failure switch) while holding the bus lock, so no delivery runs in the middle of it.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        bus.callExclusively(() -> {
            for (Resettable resettable : resettables) {
                resettable.reset();
            }
            return Boolean.TRUE;
        });
        return json(ApiJson.write(map("status", "reset")));
    }

    /**
     * Arms or disarms the sticky listener failure.
     *
     * @param listener billing, fulfilment, inventory, ordering or none
     * @return 200 {@code {"failingListener":"..."}}; 400 invalid_request for another value (the switch is unchanged)
     */
    @PostMapping("/fail")
    public ResponseEntity<String> fail(@RequestParam(value = "listener", required = false) String listener) {
        failures.arm(listener); // throws DomainException INVALID for a null or unknown value
        return json(ApiJson.write(map("failingListener", failures.current())));
    }

    /**
     * Delivers a logged event again to every subscriber.
     *
     * @param eventId an {@code EVT-} id
     * @return 200 {@code {"eventId":"..","deliveries":N}}; 400 invalid_request for a malformed id; 404 event_not_found
     */
    @PostMapping("/redeliver")
    public ResponseEntity<String> redeliver(@RequestParam(value = "eventId", required = false) String eventId) {
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw new DomainException(ErrorKind.INVALID, ApiJson.INVALID_REQUEST, "eventId must look like EVT-000001");
        }
        int deliveries = bus.redeliver(eventId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", eventId);
        body.put("deliveries", deliveries);
        return json(ApiJson.write(body));
    }

    /**
     * Retries every failed delivery, only to the subscriber that failed.
     *
     * @return 200 {@code {"redelivered":N,"stillFailing":M}}
     */
    @PostMapping("/redeliver-failed")
    public ResponseEntity<String> redeliverFailed() {
        InProcessEventBus.RedeliveryResult result = bus.redeliverFailed();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("redelivered", result.redelivered());
        body.put("stillFailing", result.stillFailing());
        return json(ApiJson.write(body));
    }

    /**
     * Shows the event log, oldest first, at most the last 1000.
     *
     * @return 200 {@code {"events":[...]}}
     */
    @GetMapping("/events")
    public ResponseEntity<String> events() {
        List<Object> events = new ArrayList<>();
        for (EventLog.Entry entry : eventLog.snapshot()) {
            EventEnvelope envelope = entry.envelope();
            List<Object> deliveries = new ArrayList<>();
            for (Delivery delivery : entry.deliveries()) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("subscriber", delivery.subscriber());
                d.put("status", delivery.status().name());
                deliveries.add(d);
            }
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("eventId", envelope.eventId());
            e.put("type", envelope.type());
            e.put("orderId", envelope.payload().orderId());
            e.put("occurredAt", ApiJson.timestamp(envelope.occurredAt()));
            e.put("deliveries", deliveries);
            events.add(e);
        }
        return json(ApiJson.write(map("events", events)));
    }

    /**
     * Describes the running app.
     *
     * @return 200 with application, fulfilment mode, failing listener and lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "modular");
        body.put("fulfilmentMode", props.fulfilmentMode());
        body.put("failingListener", failures.current());
        body.put("labEnabled", props.labEnabled());
        return json(ApiJson.write(body));
    }

    /**
     * Checks the cross-module invariants.
     *
     * @return 200 with the consistency report
     */
    @GetMapping("/consistency")
    public ResponseEntity<String> consistency() {
        ConsistencyReport.Report report = bus.callExclusively(consistency::build);
        return json(ApiJson.write(report));
    }

    private static Map<String, Object> map(String key, Object value) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(key, value);
        return body;
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
