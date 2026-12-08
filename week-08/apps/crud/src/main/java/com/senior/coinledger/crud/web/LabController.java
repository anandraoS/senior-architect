package com.senior.coinledger.crud.web;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.crud.LedgerException;
import com.senior.coinledger.crud.LedgerService;

/**
 * Role: the {@code /lab/**} endpoints of the CRUD baseline: {@code POST /lab/reset}, {@code GET /lab/info},
 * {@code POST /lab/edit-transaction}, {@code GET /lab/consistency}. Every request has already passed
 * {@link LabGuardFilter}, which also answers 404 for the whole {@code /lab/**} tree while the flag is off.
 *
 * <p>There is deliberately NO {@code /lab/events}, {@code /lab/projection/**}, {@code /lab/snapshot/**},
 * {@code /lab/append-legacy} or {@code /lab/reconcile}: the baseline has no events, no read model and no snapshots, so those
 * paths are unmapped and answer 404 {@code not_found}.
 *
 * <p>BASELINE FLAW (mutable history): {@code edit-transaction} is what "fix it in the database" does in a CRUD ledger: it
 * rewrites a history row and leaves the balance alone. {@code consistency} exposes the drift but cannot tell which side is
 * right.
 */
@RestController
@RequestMapping("/lab")
public class LabController {

    private static final Pattern VERSION = Pattern.compile("[0-9]{1,9}");
    private static final Pattern POINTS = Pattern.compile("-?[0-9]{1,18}");

    private final LedgerService service;

    /**
     * Creates the controller.
     *
     * @param service the ledger service
     */
    public LabController(LedgerService service) {
        this.service = service;
    }

    /**
     * Clears every member and restarts the transaction counter.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        service.reset();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "reset");
        return json(body);
    }

    /**
     * Describes the running application in the shape of the shared lab info.
     *
     * @return 200 with application {@code crud} and the event-sourcing fields at their "none" values
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "crud");
        body.put("storage", "memory");
        body.put("projectionMode", "none");
        body.put("projectionPaused", false);
        body.put("snapshotEvery", 0);
        body.put("schemaVersion", 0);
        body.put("labEnabled", true);
        return json(body);
    }

    /**
     * Rewrites the points of one history row without touching the balance.
     *
     * @param member  member id
     * @param version 1-based row
     * @param points  new points
     * @return 200 {@code {"memberId","version","points"}}; 400 invalid_request for a missing or malformed parameter, 404
     *         member_not_found, 404 version_not_found, 422 invalid_points
     */
    @PostMapping("/edit-transaction")
    public ResponseEntity<String> editTransaction(
            @RequestParam(name = "member", required = false) String member,
            @RequestParam(name = "version", required = false) String version,
            @RequestParam(name = "points", required = false) String points) {
        if (!LedgerService.validMemberId(member)) {
            throw LedgerException.invalidRequest("parameter 'member' must be a member id");
        }
        if (version == null || !VERSION.matcher(version).matches()) {
            throw LedgerException.invalidRequest("parameter 'version' must be a non-negative integer");
        }
        if (points == null || !POINTS.matcher(points).matches()) {
            throw LedgerException.invalidRequest("parameter 'points' must be an integer");
        }
        // BASELINE FLAW (mutable history): the row changes, the balance does not.
        LedgerService.EditResult edit = service.editTransaction(member, Integer.parseInt(version),
                Long.parseLong(points));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", edit.memberId());
        body.put("version", edit.version());
        body.put("points", edit.points());
        return json(body);
    }

    /**
     * The consistency check: balance against the signed sum of the history rows, per member.
     *
     * @return 200 {@code {"consistent":true|false,"violations":[...]}}
     */
    @GetMapping("/consistency")
    public ResponseEntity<String> consistency() {
        LedgerService.Consistency report = service.consistency();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("consistent", report.consistent());
        body.put("violations", report.violations());
        return json(body);
    }

    private static ResponseEntity<String> json(Object body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
