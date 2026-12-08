package com.senior.payplay.lab;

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
    void helpPrintsUsageWithTheFourCommandsAndReturnsZero() {
        LabTestSupport.Result result = LabTestSupport.run("--help");
        assertEquals(0, result.status());
        for (String command : new String[] {"duplicates", "webhook", "timeline", "changecost"}) {
            assertTrue(result.stdout().contains(command), command);
        }
        // the usage text itself mentions "result=done" (it documents the output), so compare whole lines
        assertFalse(result.lines().contains("result=done"), "help runs no command and prints no result line");
    }

    @Test
    void outOfRangeAndMissingOptionsExitWithTwo() {
        String base = "http://127.0.0.1:9";
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "0", "--mode", "same-key").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "201", "--mode", "same-key").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "5", "--mode", "same-key",
                "--concurrency", "65").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "5", "--mode", "sometimes").status());
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--mode", "same-key").status(), "--count missing");
        assertEquals(2, LabTestSupport.run("duplicates", "--base", base, "--count", "5", "--bogus", "1").status());
        assertEquals(2, LabTestSupport.run("timeline", "--base", base).status(), "--payment-id missing");
        assertEquals(2, LabTestSupport.run("timeline", "--base", base, "--payment-id", "PAY-000001", "--interval-ms",
                "0").status());
        assertEquals(2, LabTestSupport.run("changecost").status(), "--root missing");
    }

    @Test
    void nonLoopbackBaseIsRefusedByEveryNetworkCommand() {
        String[][] commands = {
                {"duplicates", "--base", "http://example.com:80", "--count", "1", "--mode", "same-key"},
                {"timeline", "--base", "http://10.0.0.5:20501", "--payment-id", "PAY-000001"},
                {"webhook", "--base", "http://192.168.1.10:20501", "--merchant-ref", "PAY-000001", "--event",
                        "payment.failed", "--event-id", "evt-disp-1", "--bad-signature"},
        };
        for (String[] command : commands) {
            LabTestSupport.Result result = LabTestSupport.run(command);
            assertEquals(2, result.status(), command[0] + ": " + result.stderr());
            assertTrue(result.stderr().contains("127.0.0.1 or localhost"), result.stderr());
            assertEquals("", result.stdout());
        }
    }

    @Test
    void loopbackParsingAcceptsOnlyTheTwoHostsAndRejectsTricks() {
        assertEquals("http://127.0.0.1:20501", Loopback.base("--base", "http://127.0.0.1:20501").url());
        assertEquals("https://localhost:20503", Loopback.base("--base", "https://localhost:20503/").url());
        assertEquals("http://localhost:80", Loopback.base("--base", "http://LOCALHOST").url());

        // the host is the parsed URI host, never a substring
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1@example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1.example.com:80"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://localhost.example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "ftp://127.0.0.1"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1:20501/api"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://[::1]:20501"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://0.0.0.0:20501"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "not a url"));
    }
}
