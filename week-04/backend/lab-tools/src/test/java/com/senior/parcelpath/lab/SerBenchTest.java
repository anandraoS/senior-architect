package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@code serbench} through {@link Cli#run}. Only deterministic facts are asserted (sizes, keys, exit status);
 * the timings are printed but never asserted. GENERATED / NOT EXECUTED.
 */
class SerBenchTest {

    private static final List<String> KEYS = List.of("events", "json_bytes", "protobuf_bytes", "json_gzip_bytes",
            "protobuf_gzip_bytes", "json_ns_per_op", "protobuf_ns_per_op", "iterations", "note");

    @Test
    void protobufIsSmallerThanJsonAndAllKeysArePrinted() {
        LabTestSupport.Result result = LabTestSupport.run("serbench", "--events", "20", "--iterations", "200");
        assertEquals(0, result.status(), result.stderr());
        for (String key : KEYS) {
            assertNotNull(result.get(key), "missing key " + key + " in " + result.stdout());
        }
        assertEquals("20", result.get("events"));
        assertEquals("200", result.get("iterations"));
        assertEquals("microbenchmark_not_JMH_indicative_only", result.get("note"));

        long json = Long.parseLong(result.get("json_bytes"));
        long proto = Long.parseLong(result.get("protobuf_bytes"));
        assertTrue(proto > 0 && proto < json, "protobuf " + proto + " should be smaller than json " + json);
        assertTrue(Long.parseLong(result.get("protobuf_gzip_bytes")) > 0);
        assertTrue(Long.parseLong(result.get("json_gzip_bytes")) > 0);
        assertTrue(Long.parseLong(result.get("json_ns_per_op")) >= 0);
        assertTrue(Long.parseLong(result.get("protobuf_ns_per_op")) >= 0);
    }

    @Test
    void resultDoneIsTheLastLineAndStdoutHasOnlyKeyValueLines() {
        LabTestSupport.Result result = LabTestSupport.run("serbench", "--events", "5", "--iterations", "50");
        assertEquals(0, result.status(), result.stderr());
        String[] lines = result.stdout().split("\\R");
        assertEquals("result=done", lines[lines.length - 1]);
        for (String line : lines) {
            assertTrue(line.matches("[A-Za-z0-9_]+=\\S*"), "not a key=value line: " + line);
        }
    }

    @Test
    void bothMessagesCarryTheSameContent() {
        HistoryPage page = SerBenchCommand.buildPage(20);
        HistoryReply reply = SerBenchCommand.buildReply(20);
        assertEquals(page.parcelId(), reply.getParcelId());
        assertEquals(page.items().size(), reply.getItemsCount());
        assertEquals(page.limit(), reply.getLimit());
        assertEquals(page.nextCursor(), reply.getNextCursor());
        assertEquals(page.items().get(0).location(), reply.getItems(0).getLocation());
        assertEquals(page.items().get(19).occurredAt(), reply.getItems(19).getOccurredAt());
        assertEquals("CREATED", GrpcSupport.statusName(reply.getItems(0).getStatus()));
        assertEquals("IN_TRANSIT", GrpcSupport.statusName(reply.getItems(1).getStatus()));
        assertEquals(page.items().get(1).status(), GrpcSupport.statusName(reply.getItems(1).getStatus()));
    }
}
