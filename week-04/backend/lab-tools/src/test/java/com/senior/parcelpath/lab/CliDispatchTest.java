package com.senior.parcelpath.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of command dispatch, exit statuses and the loopback-only safety rule. No test opens a network connection:
 * every refused or invalid command line is rejected while the options are parsed. GENERATED / NOT EXECUTED.
 */
class CliDispatchTest {

    @Test
    void noArgumentsIsAUsageErrorWithUsageOnStderr() {
        LabTestSupport.Result result = LabTestSupport.run();
        assertEquals(2, result.status());
        assertTrue(result.stderr().contains("usage:"), result.stderr());
        assertEquals("", result.stdout(), "stdout must stay clean on a usage error");
    }

    @Test
    void unknownCommandIsAUsageErrorWithUsageOnStderr() {
        LabTestSupport.Result result = LabTestSupport.run("frobnicate");
        assertEquals(2, result.status());
        assertTrue(result.stderr().contains("unknown command"), result.stderr());
        assertTrue(result.stderr().contains("usage:"), result.stderr());
        assertEquals("", result.stdout());
    }

    @Test
    void helpPrintsUsageAndReturnsZero() {
        LabTestSupport.Result result = LabTestSupport.run("--help");
        assertEquals(0, result.status());
        assertTrue(result.stdout().contains("usage:"), result.stdout());
        assertTrue(result.stdout().contains("grpc-call"));
        assertFalse(result.stdout().lines().anyMatch("result=done"::equals));
    }

    @Test
    void unknownOptionAndOutOfRangeValueExitWithTwo() {
        assertEquals(2, LabTestSupport.run("serbench", "--bogus", "1").status());
        assertEquals(2, LabTestSupport.run("serbench", "--events", "0").status());
        assertEquals(2, LabTestSupport.run("slowload", "--requests", "5").status(), "--base is required");
    }

    @Test
    void nonLoopbackBaseIsRefused() {
        for (String command : new String[] {"slowload", "abort", "connbench", "contract"}) {
            String[] args = switch (command) {
                case "slowload" -> new String[] {"slowload", "--base", "http://example.com:80", "--requests", "1",
                        "--concurrency", "1"};
                case "abort" -> new String[] {"abort", "--base", "http://example.com:80", "--requests", "1",
                        "--abort-after-ms", "1"};
                case "connbench" -> new String[] {"connbench", "--mode", "h1-new", "--base", "http://10.0.0.5:20401"};
                default -> new String[] {"contract", "--base", "http://192.168.1.10:20401", "--contracts", "."};
            };
            LabTestSupport.Result result = LabTestSupport.run(args);
            assertEquals(2, result.status(), command + ": " + result.stderr());
            assertTrue(result.stderr().contains("127.0.0.1 or localhost"), result.stderr());
            assertEquals("", result.stdout());
        }
    }

    @Test
    void nonLoopbackRestAndTargetsAreRefused() {
        LabTestSupport.Result parity = LabTestSupport.run("parity", "--rest", "http://example.com:20401",
                "--grpc", "127.0.0.1:20402");
        assertEquals(2, parity.status(), parity.stderr());
        assertTrue(parity.stderr().contains("--rest"), parity.stderr());

        LabTestSupport.Result parityGrpc = LabTestSupport.run("parity", "--rest", "http://127.0.0.1:20401",
                "--grpc", "example.com:20402");
        assertEquals(2, parityGrpc.status(), parityGrpc.stderr());

        assertEquals(2, LabTestSupport.run("grpcbench", "--target", "10.1.2.3:20402", "--mode", "reuse").status());
        assertEquals(2, LabTestSupport.run("grpc-call", "--target", "example.org:20402", "--method", "GetTracking",
                "--parcel", "PP-000001").status());
    }

    @Test
    void loopbackParsingAcceptsOnlyTheTwoHostsAndRejectsTricks() {
        assertEquals("http://127.0.0.1:20401", Loopback.base("--base", "http://127.0.0.1:20401").url());
        assertEquals("https://localhost:20403", Loopback.base("--base", "https://localhost:20403/").url());
        assertEquals("http://localhost:80", Loopback.base("--base", "http://LOCALHOST").url());
        assertEquals("127.0.0.1:20402", Loopback.target("--target", "127.0.0.1:20402").text());
        assertEquals("localhost:1", Loopback.target("--target", "localhost:1").text());

        // the host is the parsed URI host, never a substring
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1@example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1.example.com:80"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://localhost.example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "ftp://127.0.0.1"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1:20401/api"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://[::1]:20401"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "0.0.0.0:20402"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "127.0.0.1"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "127.0.0.1:0"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "127.0.0.1:70000"));
    }
}
