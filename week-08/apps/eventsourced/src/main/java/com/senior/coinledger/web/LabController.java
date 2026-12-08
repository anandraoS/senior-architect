package com.senior.coinledger.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.ProjectionWorker;
import com.senior.coinledger.application.ReconciliationService;
import com.senior.coinledger.application.SnapshotService;
import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.CheckpointStore;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.config.CoinLedgerProperties;
import com.senior.coinledger.domain.WalletRules;

/**
 * Web layer: the lab endpoints {@code /lab/**} of brief section 3.3. The class exists only when
 * {@code coinledger.lab.enabled=true}; {@link LabGuardFilter} answers 404 for every lab path when the flag is off and enforces
 * the Host and header guard BEFORE any method here runs. The lab is how a learner makes the event-sourcing mechanisms visible
 * (a paused projector, a duplicate or out-of-order delivery, a corrupted read model or snapshot, a legacy event schema) and how
 * the scenarios and the contract tests reset the world. POST endpoints take their parameters from the query string and read
 * no body.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "coinledger.lab.enabled", havingValue = "true")
public class LabController {

    private static final Pattern EVENT_ID = Pattern.compile("^EV-[0-9]{6}$");
    private static final Pattern SIGNED_NUMBER = Pattern.compile("^-?[0-9]{1,18}$");
    private static final Pattern STEP_MAX = Pattern.compile("^[0-9]{1,9}$");
    private static final int MAX_EVENTS_SHOWN = 1000;

    private final EventStore events;
    private final SnapshotStore snapshots;
    private final ReadModelStore readModel;
    private final CheckpointStore checkpoints;
    private final WalletQueryService query;
    private final SnapshotService snapshotService;
    private final ProjectionWorker worker;
    private final ReconciliationService reconciliation;
    private final CoinLedgerProperties props;
    private final ProjectionFacade projection;
    private final LegacyAppender legacy;

    /**
     * Creates the controller.
     *
     * @param events          the event store port
     * @param snapshots       the snapshot store port
     * @param readModel       the read model port
     * @param checkpoints     the checkpoint port
     * @param query           the strongly consistent reads
     * @param snapshotService the snapshot use case
     * @param serde           the event serialisation (legacy events)
     * @param projectionService the projector
     * @param worker          the projection worker (pause and resume)
     * @param reconciliation  the reconciliation use case
     * @param props           the bound properties
     */
    public LabController(EventStore events, SnapshotStore snapshots, ReadModelStore readModel, CheckpointStore checkpoints,
                         WalletQueryService query, SnapshotService snapshotService, EventSerde serde,
                         ProjectionService projectionService, ProjectionWorker worker,
                         ReconciliationService reconciliation, CoinLedgerProperties props) {
        this.events = events;
        this.snapshots = snapshots;
        this.readModel = readModel;
        this.checkpoints = checkpoints;
        this.query = query;
        this.snapshotService = snapshotService;
        this.worker = worker;
        this.reconciliation = reconciliation;
        this.props = props;
        this.projection = new ProjectionFacade(projectionService);
        this.legacy = new LegacyAppender(events, query, serde);
    }

    /**
     * Clears EVERYTHING a test could observe: events (the position restarts at 1), snapshots, read model, checkpoint, held events
     * and counters of the projector, the snapshot failure counter and the paused flag. The worker is paused first (it waits,
     * bounded, for a running pass), then every store is cleared while the projector lock is held, so no pass can read old
     * events or write an old checkpoint into the new world; the held events and counters of the projector are cleared inside the
     * same critical section. The worker is resumed at the end (the paused flag is false afterwards).
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        worker.pause();
        projection.resetAll(() -> {
            events.reset();
            snapshots.reset();
            readModel.reset();
            checkpoints.reset();
            snapshotService.resetCounters();
        });
        worker.resume();
        return ok(map("status", "reset"));
    }

    /**
     * Describes the running app.
     *
     * @return 200 with application, storage, projection mode, paused flag, snapshot interval, schema version and lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "eventsourced");
        body.put("storage", props.storageMode());
        body.put("projectionMode", props.projectionMode());
        body.put("projectionPaused", worker.isPaused());
        body.put("snapshotEvery", props.snapshotEvery());
        body.put("schemaVersion", EventSerde.CURRENT_SCHEMA);
        body.put("labEnabled", props.labEnabled());
        return ok(body);
    }

    /**
     * Shows the raw stored events, oldest first, at most the last 1000.
     *
     * @param member optional member filter
     * @return 200 {@code {"events":[...]}} with the RAW stored payload (a legacy row keeps its old field names)
     */
    @GetMapping("/events")
    public ResponseEntity<String> events(@RequestParam(value = "member", required = false) String member) {
        String filter = member == null ? null : memberParam(member);
        List<Map<String, Object>> items = new ArrayList<>();
        for (StoredEvent event : events.recent(filter, MAX_EVENTS_SHOWN)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("position", event.position());
            item.put("eventId", event.eventId());
            item.put("memberId", event.memberId());
            item.put("version", event.version());
            item.put("type", event.type());
            item.put("schemaVersion", event.schemaVersion());
            item.put("commandId", event.commandId());
            item.put("recordedAt", event.recordedAt());
            item.put("payload", ApiJson.parseObject(event.payload()));
            items.add(item);
        }
        return ok(map("events", items));
    }

    /**
     * Appends a SCHEMA v1 event through the normal append path.
     *
     * @param member the member id
     * @param type   {@code PointsEarned} or {@code PointsRedeemed}
     * @param amount points, 1..1000000
     * @return 201 {@code {"eventId","version","schemaVersion":1}}; 400 {@code invalid_request}; 422 {@code invalid_points} or
     *         {@code insufficient_points}
     */
    @PostMapping("/append-legacy")
    public ResponseEntity<String> appendLegacy(@RequestParam(value = "member", required = false) String member,
                                               @RequestParam(value = "type", required = false) String type,
                                               @RequestParam(value = "amount", required = false) String amount) {
        String memberId = memberParam(member);
        if (!"PointsEarned".equals(type) && !"PointsRedeemed".equals(type)) {
            throw ApiJson.invalid("type must be PointsEarned or PointsRedeemed");
        }
        long points = numberParam(amount, "amount");
        if (points < WalletRules.MIN_POINTS || points > WalletRules.MAX_POINTS) {
            throw new ApiException(422, "invalid_points");
        }
        StoredEvent stored = legacy.append(memberId, type, points);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", stored.eventId());
        body.put("version", stored.version());
        body.put("schemaVersion", stored.schemaVersion());
        return ResponseEntity.status(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }

    /**
     * Pauses the projection worker (the read model becomes visibly stale).
     *
     * @return 200 {@code {"paused":true}}
     */
    @PostMapping("/projection/pause")
    public ResponseEntity<String> pause() {
        worker.pause();
        return ok(map("paused", worker.isPaused()));
    }

    /**
     * Resumes the projection worker.
     *
     * @return 200 {@code {"paused":false}}
     */
    @PostMapping("/projection/resume")
    public ResponseEntity<String> resume() {
        worker.resume();
        return ok(map("paused", worker.isPaused()));
    }

    /**
     * Runs one projector pass now, in every mode and also while paused.
     *
     * @param max optional, 1..1000, default 1000
     * @return 200 with the numbers of this pass
     */
    @PostMapping("/projection/step")
    public ResponseEntity<String> step(@RequestParam(value = "max", required = false) String max) {
        int limit = MAX_EVENTS_SHOWN;
        if (max != null) {
            if (!STEP_MAX.matcher(max).matches()) {
                throw ApiJson.invalid("max must be an integer between 1 and 1000");
            }
            limit = Integer.parseInt(max);
            if (limit < 1 || limit > MAX_EVENTS_SHOWN) {
                throw ApiJson.invalid("max must be an integer between 1 and 1000");
            }
        }
        return ok(projection.step(limit));
    }

    /**
     * The cumulative projector counters.
     *
     * @return 200 with mode, paused flag, checkpoint, head position, lag and counters
     */
    @GetMapping("/projection/status")
    public ResponseEntity<String> status() {
        return ok(projection.status(props.projectionMode(), worker.isPaused()));
    }

    /**
     * Delivers a stored event directly to the projector, ignoring the checkpoint order.
     *
     * @param eventId an {@code EV-} id
     * @return 200 {@code {"eventId","outcome"}}; 400 {@code invalid_request}; 404 {@code event_not_found}
     */
    @PostMapping("/projection/inject")
    public ResponseEntity<String> inject(@RequestParam(value = "eventId", required = false) String eventId) {
        if (eventId == null || !EVENT_ID.matcher(eventId).matches()) {
            throw ApiJson.invalid("eventId must look like EV-000001");
        }
        StoredEvent event = events.findByEventId(eventId).orElseThrow(() -> new ApiException(404, "event_not_found"));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventId", eventId);
        body.put("outcome", projection.deliver(event));
        return ok(body);
    }

    /**
     * Rebuilds the read model from the whole event store.
     *
     * @return 200 {@code {"replayed":N,"members":M}}
     */
    @PostMapping("/projection/rebuild")
    public ResponseEntity<String> rebuild() {
        return ok(projection.rebuild());
    }

    /**
     * Overwrites the balance of a member's read-model wallet row (history untouched) so reconciliation has something to find.
     *
     * @param member  the member id
     * @param balance the wrong balance
     * @return 200 {@code {"memberId","balance"}}; 404 {@code member_not_found} without a wallet row
     */
    @PostMapping("/projection/corrupt")
    public ResponseEntity<String> corruptProjection(@RequestParam(value = "member", required = false) String member,
                                                    @RequestParam(value = "balance", required = false) String balance) {
        String memberId = memberParam(member);
        long wrong = numberParam(balance, "balance");
        if (!readModel.corrupt(memberId, wrong)) {
            throw new ApiException(404, "member_not_found");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("balance", wrong);
        return ok(body);
    }

    /**
     * Shows the stored snapshot of a member.
     *
     * @param member the member id
     * @return 200 {@code {"memberId","version","balance"}}; 404 {@code snapshot_not_found}
     */
    @GetMapping("/snapshot")
    public ResponseEntity<String> snapshot(@RequestParam(value = "member", required = false) String member) {
        String memberId = memberParam(member);
        Snapshot found = snapshots.find(memberId).orElseThrow(() -> new ApiException(404, "snapshot_not_found"));
        return ok(snapshotJson(found));
    }

    /**
     * Takes a snapshot now at the member's current version.
     *
     * @param member the member id
     * @return 200 with the snapshot; 404 {@code member_not_found} without events
     */
    @PostMapping("/snapshot/take")
    public ResponseEntity<String> takeSnapshot(@RequestParam(value = "member", required = false) String member) {
        String memberId = memberParam(member);
        if (!query.exists(memberId)) {
            throw new ApiException(404, "member_not_found");
        }
        return ok(snapshotJson(snapshotService.take(memberId)));
    }

    /**
     * Corrupts the balance of a stored snapshot (its version is kept) so reconciliation has something to find.
     *
     * @param member  the member id
     * @param balance the wrong balance
     * @return 200 with the corrupted snapshot; 404 {@code snapshot_not_found}
     */
    @PostMapping("/snapshot/corrupt")
    public ResponseEntity<String> corruptSnapshot(@RequestParam(value = "member", required = false) String member,
                                                  @RequestParam(value = "balance", required = false) String balance) {
        String memberId = memberParam(member);
        long wrong = numberParam(balance, "balance");
        Snapshot found = snapshots.find(memberId).orElseThrow(() -> new ApiException(404, "snapshot_not_found"));
        Snapshot corrupted = new Snapshot(memberId, found.version(), wrong);
        snapshots.save(corrupted);
        return ok(snapshotJson(corrupted));
    }

    /**
     * Deletes the snapshot of one member or of all members.
     *
     * @param member a member id or {@code all}
     * @return 200 {@code {"deleted":n}}
     */
    @PostMapping("/snapshot/delete")
    public ResponseEntity<String> deleteSnapshots(@RequestParam(value = "member", required = false) String member) {
        int deleted = "all".equals(member) ? snapshots.deleteAll() : snapshots.deleteOne(memberParam(member));
        return ok(map("deleted", deleted));
    }

    /**
     * Compares the three views of every member: full replay, projection, snapshot.
     *
     * @return 200 with the reconcile report (its records are declared in the order of the JSON body)
     */
    @GetMapping("/reconcile")
    public ResponseEntity<String> reconcile() {
        return ok(reconciliation.reconcile());
    }

    private Map<String, Object> snapshotJson(Snapshot snapshot) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", snapshot.memberId());
        body.put("version", snapshot.version());
        body.put("balance", snapshot.balance());
        return body;
    }

    /** A required member id query parameter; 400 {@code invalid_request} when missing or not matching. */
    private static String memberParam(String member) {
        if (member == null || !WalletRules.validMemberId(member)) {
            throw ApiJson.invalid("member must match M[0-9]{1,6}");
        }
        return member;
    }

    /** A required integral query parameter that fits a long; 400 {@code invalid_request} otherwise. */
    private static long numberParam(String raw, String name) {
        if (raw == null || !SIGNED_NUMBER.matcher(raw).matches()) {
            throw ApiJson.invalid(name + " must be an integer");
        }
        return Long.parseLong(raw);
    }

    private static Map<String, Object> map(String key, Object value) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(key, value);
        return body;
    }

    private static ResponseEntity<String> ok(Object body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
