package com.senior.parcelpath.core.contract;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The REST behaviour contract of brief section 3.1 as an executable check against a running runtime (MVC or WebFlux).
 * It is used by the contract tests of both runtimes and by the lab tool {@code contract}.
 *
 * <p>The suite never throws for a failed check: every deviation becomes one text of the form
 * {@code "check name: expected X got Y"}, transport problems included. An empty list means the contract holds. Error
 * bodies are checked by exact HTTP status and by the {@code error} code (and for the uniform error shape and for the
 * absence of stack traces).</p>
 *
 * <p>Expected state: a freshly started or reset runtime. The read-only checks come first. With a courier token the
 * suite also posts events, but only to PP-000030 (CREATED in the fixture), using event ids derived from
 * {@link System#nanoTime()} so a rerun never collides; after a first run PP-000030 is IN_TRANSIT, which the
 * IN_TRANSIT list count tolerates (40 or 41). PP-000050 and PP-000100 are never modified. The ETA checks never call
 * the courier simulator (every ETA request used here fails before that point).</p>
 */
public final class HttpContractSuite {

    private static final String JSON = "application/json";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private static final String ERROR_CONTRACT =
            "{\"name\":\"error-body\",\"required\":{\"status\":\"integer\",\"error\":\"string\",\"message\":\"string\"}}";
    private static final String TRACKING_CONTRACT = "{\"name\":\"tracking\",\"required\":{"
            + "\"parcelId\":\"string\",\"status\":\"string\",\"origin\":\"string\",\"destination\":\"string\","
            + "\"weightGrams\":\"integer\",\"eventCount\":\"integer\",\"lastEvent\":\"object\","
            + "\"lastEvent.seq\":\"integer\",\"lastEvent.status\":\"string\",\"lastEvent.location\":\"string\","
            + "\"lastEvent.note\":\"string\",\"lastEvent.occurredAt\":\"string\","
            + "\"courierId\":\"string\",\"estimatedDelivery\":\"nullable-string\"}}";
    private static final String HISTORY_CONTRACT = "{\"name\":\"history\",\"required\":{"
            + "\"parcelId\":\"string\",\"items\":\"array\",\"items[].seq\":\"integer\",\"items[].status\":\"string\","
            + "\"items[].location\":\"string\",\"items[].note\":\"string\",\"items[].occurredAt\":\"string\","
            + "\"nextCursor\":\"nullable-string\",\"limit\":\"integer\"}}";
    private static final String LIST_CONTRACT = "{\"name\":\"list\",\"required\":{"
            + "\"items\":\"array\",\"items[].parcelId\":\"string\",\"items[].status\":\"string\","
            + "\"items[].origin\":\"string\",\"items[].destination\":\"string\","
            + "\"nextCursor\":\"nullable-string\",\"limit\":\"integer\"}}";
    private static final String ADD_EVENT_CONTRACT = "{\"name\":\"add-event\",\"required\":{"
            + "\"eventId\":\"string\",\"event\":\"object\",\"event.seq\":\"integer\",\"event.status\":\"string\","
            + "\"event.location\":\"string\",\"event.occurredAt\":\"string\"}}";

    private HttpContractSuite() {
    }

    /**
     * Runs every check.
     *
     * @param baseUrl          for example {@code http://127.0.0.1:20401} (no trailing path)
     * @param courierTokenOrNull the courier token; when {@code null} the courier event checks are skipped. The token is
     *                         only sent as a request header and never appears in a failure text
     * @return the failure texts, empty when everything passed
     */
    public static List<String> run(String baseUrl, String courierTokenOrNull) {
        Objects.requireNonNull(baseUrl, "baseUrl");
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(TIMEOUT)
                .build();
        Ctx ctx = new Ctx(client, base, courierTokenOrNull);
        try {
            section(ctx, "health", () -> health(ctx));
            section(ctx, "tracking", () -> tracking(ctx));
            section(ctx, "invalid-ids", () -> invalidIds(ctx));
            section(ctx, "history", () -> history(ctx));
            section(ctx, "history-errors", () -> historyErrors(ctx));
            section(ctx, "list", () -> list(ctx));
            section(ctx, "list-errors", () -> listErrors(ctx));
            section(ctx, "routing", () -> routing(ctx));
            section(ctx, "request-id", () -> requestId(ctx));
            section(ctx, "eta", () -> eta(ctx));
            if (courierTokenOrNull != null) {
                section(ctx, "courier-events", () -> courierEvents(ctx));
            }
        } finally {
            client.close();
        }
        return ctx.failures;
    }

    /** Runs one group of checks; an unexpected exception becomes a failure instead of aborting the suite. */
    private static void section(Ctx ctx, String name, Runnable body) {
        try {
            body.run();
        } catch (RuntimeException e) {
            ctx.fail(name, "the checks to run", "unexpected " + e.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------------------------------------ sections

    private static void health(Ctx c) {
        Resp r = c.get("/actuator/health");
        c.status("health", r, 200);
        c.equalsText("health.status", "UP", asText(ContractChecker.at(parseOrNull(r.body()), "status")));
    }

    private static void tracking(Ctx c) {
        Resp r = c.get("/api/v1/parcels/PP-000050/tracking");
        c.status("tracking PP-000050", r, 200);
        c.contract("tracking PP-000050", TRACKING_CONTRACT, r);
        Object j = parseOrNull(r.body());
        c.equalsText("tracking PP-000050 parcelId", "PP-000050", asText(ContractChecker.at(j, "parcelId")));
        c.equalsText("tracking PP-000050 status", "IN_TRANSIT", asText(ContractChecker.at(j, "status")));
        c.equalsNumber("tracking PP-000050 eventCount", 45, ContractChecker.at(j, "eventCount"));
        c.equalsNumber("tracking PP-000050 lastEvent.seq", 45, ContractChecker.at(j, "lastEvent", "seq"));
        c.equalsText("tracking PP-000050 lastEvent.status", "IN_TRANSIT", asText(ContractChecker.at(j, "lastEvent", "status")));
        c.headerContains("tracking PP-000050", r, "Cache-Control", "no-store");
        c.headerPresent("tracking PP-000050", r, "X-Request-Id");

        Resp created = c.get("/api/v1/parcels/PP-000001/tracking");
        c.status("tracking PP-000001", created, 200);
        Object cj = parseOrNull(created.body());
        c.equalsText("tracking PP-000001 status", "CREATED", asText(ContractChecker.at(cj, "status")));
        c.equalsNumber("tracking PP-000001 eventCount", 1, ContractChecker.at(cj, "eventCount"));
        c.check("tracking PP-000001 estimatedDelivery is a string", ContractChecker.at(cj, "estimatedDelivery") instanceof String,
                "a timestamp string", String.valueOf(ContractChecker.at(cj, "estimatedDelivery")));

        Resp delivered = c.get("/api/v1/parcels/PP-000100/tracking");
        c.status("tracking PP-000100", delivered, 200);
        Object dj = parseOrNull(delivered.body());
        c.equalsText("tracking PP-000100 status", "DELIVERED", asText(ContractChecker.at(dj, "status")));
        c.check("tracking PP-000100 estimatedDelivery is present and null",
                ContractChecker.has(dj, "estimatedDelivery") && ContractChecker.at(dj, "estimatedDelivery") == null,
                "\"estimatedDelivery\":null", abbreviate(delivered.body()));

        c.error("tracking unknown PP-000999", c.get("/api/v1/parcels/PP-000999/tracking"), 404, "parcel_not_found");
    }

    private static void invalidIds(Ctx c) {
        String[] bad = {"PP-12", "pp-000001", "PP-0000011", "PP-00000A", "%20"};
        for (String id : bad) {
            c.error("tracking invalid id " + id, c.get("/api/v1/parcels/" + id + "/tracking"), 400, "invalid_parcel_id");
        }
        c.error("history invalid id PP-12", c.get("/api/v1/parcels/PP-12/history"), 400, "invalid_parcel_id");
        c.error("eta invalid id PP-12", c.get("/api/v1/parcels/PP-12/eta"), 400, "invalid_parcel_id");
    }

    private static void history(Ctx c) {
        String cursor = null;
        int expectedSeq = 1;
        int[] pageSizes = {20, 20, 5};
        for (int page = 0; page < pageSizes.length; page++) {
            String label = "history PP-000050 page " + (page + 1);
            String path = "/api/v1/parcels/PP-000050/history?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            Resp r = c.get(path);
            c.status(label, r, 200);
            c.contract(label, HISTORY_CONTRACT, r);
            Object j = parseOrNull(r.body());
            Object items = ContractChecker.at(j, "items");
            if (!(items instanceof List<?> list)) {
                return;
            }
            c.equalsNumber(label + " size", pageSizes[page], list.size());
            c.equalsNumber(label + " limit", 20, ContractChecker.at(j, "limit"));
            for (Object item : list) {
                Object seq = ContractChecker.at(item, "seq");
                c.equalsNumber(label + " seq continuity", expectedSeq, seq);
                expectedSeq++;
            }
            Object next = ContractChecker.at(j, "nextCursor");
            if (page < pageSizes.length - 1) {
                c.check(label + " nextCursor is a string", next instanceof String s && !s.isEmpty(),
                        "a non-empty cursor", String.valueOf(next));
                if (!(next instanceof String)) {
                    return;
                }
                cursor = (String) next;
            } else {
                c.check(label + " nextCursor is null", ContractChecker.has(j, "nextCursor") && next == null,
                        "\"nextCursor\":null", String.valueOf(next));
            }
        }
        c.equalsNumber("history PP-000050 total events walked", 45, expectedSeq - 1);

        Resp all = c.get("/api/v1/parcels/PP-000050/history?limit=100");
        c.status("history limit=100", all, 200);
        Object aj = parseOrNull(all.body());
        c.equalsNumber("history limit=100 size", 45, sizeOf(ContractChecker.at(aj, "items")));
        c.equalsNumber("history limit=100 limit", 100, ContractChecker.at(aj, "limit"));
        c.check("history limit=100 nextCursor is null", ContractChecker.has(aj, "nextCursor")
                && ContractChecker.at(aj, "nextCursor") == null, "\"nextCursor\":null", abbreviate(all.body()));

        Resp dflt = c.get("/api/v1/parcels/PP-000050/history");
        c.status("history default limit", dflt, 200);
        Object dj = parseOrNull(dflt.body());
        c.equalsNumber("history default limit value", 20, ContractChecker.at(dj, "limit"));
        c.equalsNumber("history default limit size", 20, sizeOf(ContractChecker.at(dj, "items")));
        c.headerContains("history", dflt, "Cache-Control", "no-store");

        c.error("history unknown PP-000999", c.get("/api/v1/parcels/PP-000999/history"), 404, "parcel_not_found");
    }

    private static void historyErrors(Ctx c) {
        String[] badLimits = {"0", "101", "abc", "-1"};
        for (String limit : badLimits) {
            c.error("history limit=" + limit, c.get("/api/v1/parcels/PP-000050/history?limit=" + limit), 400, "invalid_limit");
        }
        c.error("history cursor garbage", c.get("/api/v1/parcels/PP-000050/history?cursor=not-a-cursor"), 400, "invalid_cursor");
        String listCursor = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("l1:PP-000001".getBytes(StandardCharsets.UTF_8));
        c.error("history cursor of the list kind", c.get("/api/v1/parcels/PP-000050/history?cursor=" + listCursor),
                400, "invalid_cursor");
    }

    private static void list(Ctx c) {
        Resp all = c.get("/api/v1/parcels?limit=100");
        c.status("list limit=100", all, 200);
        c.contract("list limit=100", LIST_CONTRACT, all);
        Object aj = parseOrNull(all.body());
        c.equalsNumber("list limit=100 size", 100, sizeOf(ContractChecker.at(aj, "items")));
        c.equalsNumber("list limit=100 limit", 100, ContractChecker.at(aj, "limit"));
        c.check("list limit=100 nextCursor is null", ContractChecker.has(aj, "nextCursor")
                && ContractChecker.at(aj, "nextCursor") == null, "\"nextCursor\":null", abbreviate(all.body()));
        if (ContractChecker.at(aj, "items") instanceof List<?> items && items.size() == 100) {
            c.equalsText("list first id", "PP-000001", asText(ContractChecker.at(items.get(0), "parcelId")));
            c.equalsText("list last id", "PP-000100", asText(ContractChecker.at(items.get(99), "parcelId")));
        }

        Resp dflt = c.get("/api/v1/parcels");
        c.status("list default limit", dflt, 200);
        Object dj = parseOrNull(dflt.body());
        c.equalsNumber("list default limit value", 20, ContractChecker.at(dj, "limit"));
        c.equalsNumber("list default size", 20, sizeOf(ContractChecker.at(dj, "items")));
        c.check("list default nextCursor is a string", ContractChecker.at(dj, "nextCursor") instanceof String,
                "a cursor", String.valueOf(ContractChecker.at(dj, "nextCursor")));

        // PP-000030 is CREATED in the fixture; a previous run of the courier checks moves it to IN_TRANSIT.
        Resp p30 = c.get("/api/v1/parcels/PP-000030/tracking");
        boolean drifted = "IN_TRANSIT".equals(asText(ContractChecker.at(parseOrNull(p30.body()), "status")));
        int expectedInTransit = drifted ? 41 : 40;
        walkStatus(c, "IN_TRANSIT", 15, expectedInTransit);
        walkStatus(c, "DELIVERED", 100, 30);
    }

    /** Follows the cursors of a status-filtered list until nextCursor is null and checks count, order and status. */
    private static void walkStatus(Ctx c, String status, int pageLimit, int expectedCount) {
        String label = "list status=" + status;
        String cursor = null;
        int count = 0;
        String previousId = "";
        Set<String> seen = new HashSet<>();
        for (int guard = 0; guard < 20; guard++) {
            String path = "/api/v1/parcels?status=" + status + "&limit=" + pageLimit
                    + (cursor == null ? "" : "&cursor=" + cursor);
            Resp r = c.get(path);
            c.status(label + " page " + (guard + 1), r, 200);
            Object j = parseOrNull(r.body());
            if (!(ContractChecker.at(j, "items") instanceof List<?> items)) {
                return;
            }
            for (Object item : items) {
                String id = asText(ContractChecker.at(item, "parcelId"));
                c.equalsText(label + " item status", status, asText(ContractChecker.at(item, "status")));
                c.check(label + " ids ascending and unique", id != null && id.compareTo(previousId) > 0 && seen.add(id),
                        "an id greater than " + previousId, String.valueOf(id));
                previousId = id == null ? previousId : id;
                count++;
            }
            Object next = ContractChecker.at(j, "nextCursor");
            if (next == null) {
                c.equalsNumber(label + " total count", expectedCount, count);
                return;
            }
            if (!(next instanceof String)) {
                c.fail(label + " nextCursor", "a string or null", String.valueOf(next));
                return;
            }
            cursor = (String) next;
        }
        c.fail(label, "the cursor chain to end within 20 pages", "no end");
    }

    private static void listErrors(Ctx c) {
        c.error("list status=lost", c.get("/api/v1/parcels?status=lost"), 400, "invalid_status");
        c.error("list status=in_transit (lower case)", c.get("/api/v1/parcels?status=in_transit"), 400, "invalid_status");
        String[] badLimits = {"0", "101", "abc"};
        for (String limit : badLimits) {
            c.error("list limit=" + limit, c.get("/api/v1/parcels?limit=" + limit), 400, "invalid_limit");
        }
        c.error("list cursor garbage", c.get("/api/v1/parcels?cursor=not-a-cursor"), 400, "invalid_cursor");
        String historyCursor = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("h1:5".getBytes(StandardCharsets.UTF_8));
        c.error("list cursor of the history kind", c.get("/api/v1/parcels?cursor=" + historyCursor), 400, "invalid_cursor");
    }

    private static void routing(Ctx c) {
        c.error("unknown path /api/v1/nothing", c.get("/api/v1/nothing"), 404, "not_found");
        c.error("unknown path /nothing", c.get("/nothing"), 404, "not_found");
        // A small body with an explicit Content-Length, so the 411 body-size filter of both runtimes cannot answer first.
        c.error("POST on tracking", c.send("POST", "/api/v1/parcels/PP-000050/tracking", JSON, "{}"), 405, "method_not_allowed");
        c.error("DELETE on tracking", c.send("DELETE", "/api/v1/parcels/PP-000050/tracking", null, null), 405, "method_not_allowed");
    }

    private static void requestId(Ctx c) {
        Resp ok = c.get("/api/v1/parcels/PP-000050/tracking", "X-Request-Id", "contract-Req_01");
        c.equalsText("X-Request-Id echo", "contract-Req_01", ok.header("X-Request-Id"));
        Resp bad = c.get("/api/v1/parcels/PP-000050/tracking", "X-Request-Id", "bad id!");
        String replaced = bad.header("X-Request-Id");
        c.check("X-Request-Id invalid is replaced", replaced != null && !replaced.equals("bad id!") && replaced.length() >= 8,
                "a generated id", String.valueOf(replaced));
        Resp tooLong = c.get("/api/v1/parcels/PP-000050/tracking", "X-Request-Id", "a".repeat(65));
        String replacedLong = tooLong.header("X-Request-Id");
        c.check("X-Request-Id of 65 characters is replaced", replacedLong != null && replacedLong.length() != 65,
                "a generated id", String.valueOf(replacedLong));
        Resp err = c.get("/api/v1/parcels/PP-12/tracking", "X-Request-Id", "contract-Req_02");
        c.equalsText("X-Request-Id echo on an error response", "contract-Req_02", err.header("X-Request-Id"));
    }

    private static void eta(Ctx c) {
        // PP-000001 is CREATED and never modified: a valid deadline would call the courier, an invalid one must not.
        String[] badDeadlines = {"0", "5001", "abc", "-5"};
        for (String deadline : badDeadlines) {
            c.error("eta X-Deadline-Ms=" + deadline,
                    c.get("/api/v1/parcels/PP-000001/eta", "X-Deadline-Ms", deadline), 400, "invalid_deadline");
        }
        c.error("eta unknown PP-000999", c.get("/api/v1/parcels/PP-000999/eta"), 404, "parcel_not_found");
        c.error("eta on a delivered parcel PP-000100", c.get("/api/v1/parcels/PP-000100/eta"), 409, "already_delivered");
    }

    private static void courierEvents(Ctx c) {
        final String target = "/api/v1/parcels/PP-000030/events";
        final String run = Long.toString(System.nanoTime());
        final String token = c.token;
        final String[] auth = {"X-Courier-Token", token};
        final String valid = eventJson("ct-" + run + "-v", "IN_TRANSIT", "Aster Hub", "contract suite");

        c.error("events without token", c.send("POST", target, JSON, valid), 401, "unauthorized");
        c.error("events with a wrong token", c.send("POST", target, JSON, valid, "X-Courier-Token", "wrong-token-for-suite"),
                401, "unauthorized");
        c.error("events with an unknown parcel", c.send("POST", "/api/v1/parcels/PP-000999/events", JSON, valid, auth),
                404, "parcel_not_found");
        c.error("events with an invalid parcel id", c.send("POST", "/api/v1/parcels/PP-12/events", JSON, valid, auth),
                400, "invalid_parcel_id");
        c.error("events with a wrong media type", c.send("POST", target, "text/plain", valid, auth),
                415, "unsupported_media_type");
        c.error("events with malformed JSON",
                c.send("POST", target, JSON, "{\"eventId\": \"ct-" + run + "-m\", \"status\":", auth), 400, "malformed_json");
        c.error("events with an unknown property",
                c.send("POST", target, JSON, "{\"eventId\":\"ct-" + run + "-u\",\"status\":\"IN_TRANSIT\","
                        + "\"location\":\"Aster Hub\",\"color\":\"red\"}", auth), 400, "invalid_request");
        c.error("events with a missing property",
                c.send("POST", target, JSON, "{\"eventId\":\"ct-" + run + "-p\",\"status\":\"IN_TRANSIT\"}", auth),
                400, "invalid_request");
        c.error("events with a short eventId",
                c.send("POST", target, JSON, eventJson("short", "IN_TRANSIT", "Aster Hub", null), auth), 400, "invalid_request");
        c.error("events with an invalid location",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-l", "IN_TRANSIT", "<script>", null), auth),
                400, "invalid_request");
        c.error("events with a note of 201 characters",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-n", "IN_TRANSIT", "Aster Hub", "n".repeat(201)), auth),
                400, "invalid_request");
        c.error("events with an invalid status",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-s", "LOST", "Aster Hub", null), auth), 400, "invalid_status");
        c.error("events posting CREATED",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-c", "CREATED", "Aster Hub", null), auth),
                409, "invalid_transition");

        // Oversize body: 16384 bytes is the limit, this body is about 17 KB (Content-Length is set by the client).
        c.error("events with an oversize body",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-o", "IN_TRANSIT", "Aster Hub", "n".repeat(17000)), auth),
                413, "payload_too_large");

        long before = eventCountOf(c, "PP-000030");
        Resp created = c.send("POST", target, JSON, valid, auth);
        c.status("events valid IN_TRANSIT", created, 201);
        c.contract("events valid IN_TRANSIT", ADD_EVENT_CONTRACT, created);
        Object cj = parseOrNull(created.body());
        c.check("events valid IN_TRANSIT replayed is false", Boolean.FALSE.equals(ContractChecker.at(cj, "replayed")),
                "\"replayed\":false", abbreviate(created.body()));
        c.equalsText("events valid IN_TRANSIT eventId", "ct-" + run + "-v", asText(ContractChecker.at(cj, "eventId")));
        c.equalsNumber("events valid IN_TRANSIT seq", before + 1, ContractChecker.at(cj, "event", "seq"));

        Resp replay = c.send("POST", target, JSON, valid, auth);
        c.status("events same body again", replay, 200);
        Object rj = parseOrNull(replay.body());
        c.check("events same body again replayed is true", Boolean.TRUE.equals(ContractChecker.at(rj, "replayed")),
                "\"replayed\":true", abbreviate(replay.body()));
        c.equalsNumber("events same body again seq", before + 1, ContractChecker.at(rj, "event", "seq"));
        c.equalsNumber("events count after the replay", before + 1, eventCountOf(c, "PP-000030"));

        c.error("events same eventId with another location",
                c.send("POST", target, JSON, eventJson("ct-" + run + "-v", "IN_TRANSIT", "Birch Depot", "contract suite"), auth),
                409, "event_id_reused");
        c.equalsNumber("events count after event_id_reused", before + 1, eventCountOf(c, "PP-000030"));

        long deliveredBefore = eventCountOf(c, "PP-000100");
        c.error("events IN_TRANSIT after DELIVERED",
                c.send("POST", "/api/v1/parcels/PP-000100/events", JSON,
                        eventJson("ct-" + run + "-d", "IN_TRANSIT", "Aster Hub", null), auth),
                409, "invalid_transition");
        c.equalsNumber("events count of PP-000100 unchanged", deliveredBefore, eventCountOf(c, "PP-000100"));
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static long eventCountOf(Ctx c, String parcelId) {
        Resp r = c.get("/api/v1/parcels/" + parcelId + "/tracking");
        Object count = ContractChecker.at(parseOrNull(r.body()), "eventCount");
        return count instanceof Number n ? n.longValue() : -1L;
    }

    /** Builds a request body from plain ASCII values that need no escaping; a null note is left out. */
    private static String eventJson(String eventId, String status, String location, String note) {
        StringBuilder sb = new StringBuilder("{\"eventId\":\"").append(eventId)
                .append("\",\"status\":\"").append(status)
                .append("\",\"location\":\"").append(location).append('"');
        if (note != null) {
            sb.append(",\"note\":\"").append(note).append('"');
        }
        return sb.append('}').toString();
    }

    private static Object parseOrNull(String body) {
        try {
            return ContractChecker.parse(body);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String asText(Object value) {
        return value instanceof String s ? s : null;
    }

    private static int sizeOf(Object value) {
        return value instanceof List<?> list ? list.size() : -1;
    }

    private static String abbreviate(String body) {
        if (body == null) {
            return "null";
        }
        String flat = body.replace('\n', ' ').replace('\r', ' ');
        return flat.length() <= 200 ? flat : flat.substring(0, 200) + "...";
    }

    /** One HTTP answer; status -1 means the exchange failed before an answer arrived (the body holds the reason). */
    private record Resp(int status, String body, HttpHeaders headers) {
        String header(String name) {
            return headers.firstValue(name).orElse(null);
        }
    }

    /** Shared state of one run: the client, the base URL, the optional token and the collected failures. */
    private static final class Ctx {
        private final HttpClient client;
        private final String base;
        private final String token;
        private final List<String> failures = new ArrayList<>();

        Ctx(HttpClient client, String base, String token) {
            this.client = client;
            this.base = base;
            this.token = token;
        }

        void fail(String name, String expected, String got) {
            failures.add(name + ": expected " + expected + " got " + got);
        }

        void check(String name, boolean ok, String expected, String got) {
            if (!ok) {
                fail(name, expected, got);
            }
        }

        void equalsText(String name, String expected, String actual) {
            if (!Objects.equals(expected, actual)) {
                fail(name, String.valueOf(expected), String.valueOf(actual));
            }
        }

        void equalsNumber(String name, long expected, Object actual) {
            if (!(actual instanceof Number n) || n.longValue() != expected) {
                fail(name, Long.toString(expected), String.valueOf(actual));
            }
        }

        void status(String name, Resp r, int expected) {
            if (r.status() != expected) {
                fail(name, "status " + expected, describe(r));
            }
        }

        void headerContains(String name, Resp r, String header, String fragment) {
            String value = r.header(header);
            if (value == null || !value.contains(fragment)) {
                fail(name + " header " + header, "a value containing " + fragment, String.valueOf(value));
            }
        }

        void headerPresent(String name, Resp r, String header) {
            if (r.header(header) == null) {
                fail(name + " header " + header, "a value", "no header");
            }
        }

        void contract(String name, String contractJson, Resp r) {
            if (r.status() < 0) {
                return;
            }
            for (String failure : ContractChecker.check(contractJson, r.body())) {
                failures.add(name + ": expected the contract to hold got " + failure);
            }
        }

        /** Exact status, exact error code, uniform error body shape, and no internals in the body. */
        void error(String name, Resp r, int expectedStatus, String expectedCode) {
            if (r.status() != expectedStatus) {
                fail(name, "status " + expectedStatus + " " + expectedCode, describe(r));
                return;
            }
            Object json = parseOrNull(r.body());
            String code = asText(ContractChecker.at(json, "error"));
            if (!expectedCode.equals(code)) {
                fail(name, "error " + expectedCode, "error " + code);
            }
            Object bodyStatus = ContractChecker.at(json, "status");
            if (!(bodyStatus instanceof Number n) || n.intValue() != expectedStatus) {
                fail(name, "body status " + expectedStatus, String.valueOf(bodyStatus));
            }
            for (String failure : ContractChecker.check(ERROR_CONTRACT, r.body())) {
                failures.add(name + ": expected the error body shape got " + failure);
            }
            String body = r.body() == null ? "" : r.body();
            if (body.contains("Exception") || body.contains("\tat ") || body.contains("com.senior.")) {
                fail(name, "an error body without internals", abbreviate(body));
            }
        }

        Resp get(String path, String... headers) {
            return send("GET", path, null, null, headers);
        }

        /**
         * Sends one request. {@code headers} are name/value pairs. A transport problem (refused, reset, timeout)
         * is returned as status -1 so the caller records a normal failure.
         */
        Resp send(String method, String path, String contentType, String body, String... headers) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(TIMEOUT);
            for (int i = 0; i + 1 < headers.length; i += 2) {
                builder.header(headers[i], headers[i + 1]);
            }
            if (contentType != null) {
                builder.header("Content-Type", contentType);
            }
            HttpRequest.BodyPublisher publisher = body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
            HttpRequest request = builder.method(method, publisher).build();
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                return new Resp(response.statusCode(), response.body(), response.headers());
            } catch (IOException e) {
                return transportFailure(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return transportFailure(e);
            }
        }

        private static Resp transportFailure(Exception e) {
            return new Resp(-1, "transport error " + e.getClass().getSimpleName(),
                    HttpHeaders.of(Map.of(), (name, value) -> true));
        }

        private String describe(Resp r) {
            return "status " + r.status() + " body " + abbreviate(r.body());
        }
    }
}
