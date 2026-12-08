package com.senior.coinledger.web;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.domain.WalletRules;
import com.senior.coinledger.domain.WalletState;

/**
 * Web layer, QUERY side of CQRS: the five reads of brief section 3.2, split by consistency.
 * <ul>
 *   <li>{@code /wallet} is STRONGLY consistent: it replays events (snapshot plus tail) through {@link WalletQueryService} and
 *       never touches the read model; {@code ?asOfVersion=N} is time travel (replay of the first N events);</li>
 *   <li>{@code /balance} and {@code /history} come from the READ MODEL, which a projector fills asynchronously: they carry
 *       {@code asOfVersion} (last version projected), {@code headVersion} (the event store's version) and {@code stale}, so a
 *       client can see how far behind the read side is;</li>
 *   <li>{@code /members} lists every member that has at least one event (event store).</li>
 * </ul>
 * Member ids that do not match the id pattern are answered like unknown members (404 {@code member_not_found}).
 */
@RestController
@RequestMapping("/api/v1/members")
public class QueryController {

    private static final Pattern AS_OF = Pattern.compile("^[0-9]{1,18}$");

    private final WalletQueryService query;
    private final EventStore events;
    private final ReadModelStore readModel;

    /**
     * Creates the controller.
     *
     * @param query     the strongly consistent reads (replay)
     * @param events    the event store port (member list, head version)
     * @param readModel the read model port (balance, history)
     */
    public QueryController(WalletQueryService query, EventStore events, ReadModelStore readModel) {
        this.query = query;
        this.events = events;
        this.readModel = readModel;
    }

    /**
     * Lists the members that have events.
     *
     * @return 200 {@code {"members":[...]}} sorted by numeric id, then text
     */
    @GetMapping
    public ResponseEntity<String> members() {
        List<String> ids = new ArrayList<>(events.memberIds());
        ids.sort(Comparator.<String>comparingLong(QueryController::numericPart).thenComparing(Comparator.<String>naturalOrder()));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("members", ids);
        return ok(body);
    }

    /**
     * The wallet, strongly consistent.
     *
     * @param memberId  the member id
     * @param asOfVersion optional version for time travel
     * @return 200 {@code {"memberId","balance","version"}}; 400 {@code invalid_request} for a bad {@code asOfVersion}; 404
     *         {@code member_not_found} or {@code version_not_found}
     */
    @GetMapping("/{memberId}/wallet")
    public ResponseEntity<String> wallet(@PathVariable("memberId") String memberId,
                                         @RequestParam(value = "asOfVersion", required = false) String asOfVersion) {
        Long asOf = null;
        if (asOfVersion != null) {
            if (!AS_OF.matcher(asOfVersion).matches()) {
                throw ApiJson.invalid("asOfVersion must be a non-negative integer");
            }
            asOf = Long.valueOf(asOfVersion);
        }
        requireMember(memberId);
        WalletState state;
        if (asOf == null) {
            state = query.currentState(memberId);
        } else {
            if (asOf > events.currentVersion(memberId)) {
                throw new ApiException(404, "version_not_found");
            }
            state = query.stateAsOf(memberId, asOf.intValue());
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("balance", state.balance());
        body.put("version", state.version());
        return ok(body);
    }

    /**
     * The balance from the read model.
     *
     * @param memberId the member id
     * @return 200 {@code {"memberId","balance","asOfVersion","headVersion","stale"}}; 404 {@code member_not_found}
     */
    @GetMapping("/{memberId}/balance")
    public ResponseEntity<String> balance(@PathVariable("memberId") String memberId) {
        requireMember(memberId);
        // Read the projection FIRST and the head AFTER: the head only grows, so asOfVersion can never exceed headVersion.
        WalletView view = readModel.wallet(memberId).orElse(null);
        int asOfVersion = view == null ? 0 : view.lastVersion();
        long balance = view == null ? 0L : view.balance();
        int head = events.currentVersion(memberId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("balance", balance);
        body.put("asOfVersion", asOfVersion);
        body.put("headVersion", head);
        body.put("stale", asOfVersion < head);
        return ok(body);
    }

    /**
     * The history from the read model.
     *
     * @param memberId the member id
     * @return 200 with the entries ordered by version; 404 {@code member_not_found}
     */
    @GetMapping("/{memberId}/history")
    public ResponseEntity<String> history(@PathVariable("memberId") String memberId) {
        requireMember(memberId);
        List<HistoryEntry> rows = readModel.history(memberId);
        // asOfVersion comes from the rows themselves, so entries and asOfVersion always describe the same state.
        int asOfVersion = rows.isEmpty() ? 0 : rows.get(rows.size() - 1).version();
        int head = events.currentVersion(memberId);
        List<Map<String, Object>> entries = new ArrayList<>();
        for (HistoryEntry row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("version", row.version());
            entry.put("eventId", row.eventId());
            entry.put("type", row.type());
            entry.put("points", row.points());
            entry.put("reason", row.reason());
            entry.put("recordedAt", row.recordedAt());
            entry.put("balanceAfter", row.balanceAfter());
            entries.add(entry);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("asOfVersion", asOfVersion);
        body.put("headVersion", head);
        body.put("stale", asOfVersion < head);
        body.put("entries", entries);
        return ok(body);
    }

    /** 404 {@code member_not_found} for a malformed id and for a member without events. */
    private void requireMember(String memberId) {
        if (!WalletRules.validMemberId(memberId) || !query.exists(memberId)) {
            throw new ApiException(404, "member_not_found");
        }
    }

    private static long numericPart(String memberId) {
        try {
            return Long.parseLong(memberId.substring(1));
        } catch (RuntimeException e) {
            return Long.MAX_VALUE;
        }
    }

    private static ResponseEntity<String> ok(Map<String, Object> body) {
        return ResponseEntity.status(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
