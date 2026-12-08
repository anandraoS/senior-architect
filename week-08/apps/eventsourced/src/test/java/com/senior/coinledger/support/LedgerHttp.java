package com.senior.coinledger.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Role: test support of the Spring-context tests of the event-sourced app (not production code, no Spring import). It
 * wraps the shared {@link ContractClient} with the calls every scenario repeats: commands, the lab endpoints with the lab
 * header, one projector pass, and the contract error assertion. Everything goes through HTTP, so a test cannot reach
 * into an internal class and the tests read like the scenarios of the curriculum.
 */
public final class LedgerHttp {

    /** The header the lab guard demands on every POST to /lab/**. */
    public static final Map<String, String> LAB = Map.of("X-CoinLedger-Lab", "1");

    private final ContractClient client;

    /**
     * Creates a helper for one running application.
     *
     * @param baseUrl for example {@code http://127.0.0.1:54321}
     */
    public LedgerHttp(String baseUrl) {
        this.client = new ContractClient(baseUrl);
    }

    /** The underlying client, for requests that need their own method, body or headers. */
    public ContractClient client() {
        return client;
    }

    // ------------------------------------------------------------------ commands

    /** POST an earn command without reason and without expectedVersion. */
    public ContractClient.Response earn(String member, String commandId, long points) {
        return command("earn", member, commandBody(commandId, points, ""));
    }

    /** POST a redeem command without reason and without expectedVersion. */
    public ContractClient.Response redeem(String member, String commandId, long points) {
        return command("redeem", member, commandBody(commandId, points, ""));
    }

    /** POST an earn command carrying {@code expectedVersion}. */
    public ContractClient.Response earnAt(String member, String commandId, long points, int expectedVersion) {
        return command("earn", member, commandBody(commandId, points, ",\"expectedVersion\":" + expectedVersion));
    }

    /** POST a redeem command carrying {@code expectedVersion}. */
    public ContractClient.Response redeemAt(String member, String commandId, long points, int expectedVersion) {
        return command("redeem", member, commandBody(commandId, points, ",\"expectedVersion\":" + expectedVersion));
    }

    private ContractClient.Response command(String verb, String member, String body) {
        return client.post("/api/v1/members/" + member + "/" + verb, body, Map.of());
    }

    private static String commandBody(String commandId, long points, String extraFields) {
        return "{\"commandId\":\"" + commandId + "\",\"points\":" + points + extraFields + "}";
    }

    /** Sends an earn that must succeed with 201 and returns the parsed body. */
    public JsonNode earned(String member, String commandId, long points) {
        return json(earn(member, commandId, points), 201);
    }

    /** Sends a redeem that must succeed with 201 and returns the parsed body. */
    public JsonNode redeemed(String member, String commandId, long points) {
        return json(redeem(member, commandId, points), 201);
    }

    // ------------------------------------------------------------------ plain reads and lab calls

    /** GET without headers. */
    public ContractClient.Response get(String path) {
        return client.get(path);
    }

    /** POST to a lab path with the lab header and no body. */
    public ContractClient.Response labPost(String path) {
        return client.post(path, null, LAB);
    }

    /** Asserts the status and returns the parsed body; the body is part of the failure message. */
    public static JsonNode json(ContractClient.Response response, int expectedStatus) {
        assertEquals(expectedStatus, response.status(), "unexpected answer: " + response.body());
        return Json.tree(response.body());
    }

    /** GET that must answer 200; returns the parsed body. */
    public JsonNode getJson(String path) {
        return json(client.get(path), 200);
    }

    /** Lab POST that must answer 200; returns the parsed body. */
    public JsonNode labPostJson(String path) {
        return json(labPost(path), 200);
    }

    /** POST /lab/reset, which must answer 200. */
    public void reset() {
        assertEquals("reset", Json.str(labPostJson("/lab/reset"), "status"));
    }

    /** One projector pass of at most 1000 events (the default of the endpoint). */
    public JsonNode step() {
        return labPostJson("/lab/projection/step");
    }

    /** One projector pass of at most {@code max} events. */
    public JsonNode step(int max) {
        return labPostJson("/lab/projection/step?max=" + max);
    }

    /** The cumulative projector status. */
    public JsonNode status() {
        return getJson("/lab/projection/status");
    }

    /** The array of stored events (all members, oldest first). */
    public JsonNode events() {
        return getJson("/lab/events").path("events");
    }

    /** The array of stored events of one member. */
    public JsonNode events(String member) {
        return getJson("/lab/events?member=" + member).path("events");
    }

    /** The reconciliation report. */
    public JsonNode reconcile() {
        return getJson("/lab/reconcile");
    }

    // ------------------------------------------------------------------ assertions

    /** Asserts the contract error body: status, error code and exactly the three fields in order. */
    public static void assertError(ContractClient.Response response, int status, String code) {
        assertEquals(status, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals(code, Json.str(body, "error"), response.body());
        assertEquals((long) status, Json.num(body, "status"), response.body());
        assertEquals(List.of("status", "error", "message"), Json.names(body), response.body());
    }

    // ------------------------------------------------------------------ concurrency

    /**
     * Runs the tasks on one thread each and releases them together through a barrier, so the requests really overlap.
     * Every wait is bounded (barrier 10 s, each result 30 s); a failure of a task or a timeout is an unchecked failure of
     * the calling test.
     *
     * @param tasks the requests to send
     * @return the responses in the order of the tasks
     */
    public static List<ContractClient.Response> runTogether(List<Supplier<ContractClient.Response>> tasks) {
        CyclicBarrier barrier = new CyclicBarrier(tasks.size());
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<ContractClient.Response>> futures = new ArrayList<>();
            for (Supplier<ContractClient.Response> task : tasks) {
                futures.add(pool.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return task.get();
                }));
            }
            List<ContractClient.Response> results = new ArrayList<>();
            for (Future<ContractClient.Response> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("the parallel run was interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("the parallel run failed: " + e, e);
        } finally {
            pool.shutdownNow();
        }
    }
}
