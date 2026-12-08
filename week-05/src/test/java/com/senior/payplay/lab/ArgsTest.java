package com.senior.payplay.lab;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the strict argument parser. GENERATED / NOT EXECUTED. */
class ArgsTest {

    private static final Set<String> VALUES = Set.of("base", "requests", "mode", "big", "id");
    private static final Set<String> FLAGS = Set.of("bad-signature");
    private static final Pattern ID = Pattern.compile("^PAY-[0-9]{6}$");

    private static Args parse(String... argv) {
        return Args.parse(argv, VALUES, FLAGS);
    }

    @Test
    void defaultsApplyWhenAbsent() {
        Args args = parse();
        assertEquals(200, args.integer("requests", 200, 1, 1000));
        assertEquals("x", args.string("base", "x"));
        assertNull(args.string("base", null));
        assertEquals("same-key", args.choice("mode", "same-key", "same-key", "different-keys"));
        assertEquals(5L, args.longValue("big", 5L, 1L, 10L));
        assertEquals("PAY-000001", args.matching("id", "PAY-000001", ID, "a payment id"));
        assertFalse(args.flag("bad-signature"));
        assertFalse(args.has("base"));
    }

    @Test
    void valuesAndFlagsAreParsed() {
        Args args = parse("--base", "http://127.0.0.1:20501", "--requests", "50", "--bad-signature", "--mode",
                "different-keys", "--id", "PAY-000007", "--big", "9000000000");
        assertEquals("http://127.0.0.1:20501", args.required("base"));
        assertEquals(50, args.integer("requests", 200, 1, 1000));
        assertTrue(args.flag("bad-signature"));
        assertEquals("different-keys", args.requiredChoice("mode", "same-key", "different-keys"));
        assertEquals("PAY-000007", args.matching("id", null, ID, "a payment id"));
        assertEquals(9_000_000_000L, args.longValue("big", 0, 0, 10_000_000_000L));
    }

    @Test
    void outOfRangeNonNumericAndMisshapenValuesAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--requests", "0").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "1001").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "ten").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--id", "PAY-12").matching("id", null, ID, "a payment id"));
        assertThrows(Args.UsageException.class, () -> parse("--mode", "bogus").choice("mode", null, "same-key"));
        assertThrows(Args.UsageException.class, () -> parse().required("base"));
        assertEquals(1000, parse("--requests", "1000").integer("requests", 200, 1, 1000));
        assertEquals(1, parse("--requests", "1").integer("requests", 200, 1, 1000));
    }

    @Test
    void unknownOptionIsAUsageErrorAndDoesNotEchoTheValue() {
        Args.UsageException unknown = assertThrows(Args.UsageException.class, () -> parse("--nope", "1"));
        assertTrue(unknown.getMessage().contains("--nope"));
        Args.UsageException equalsForm = assertThrows(Args.UsageException.class, () -> parse("--base=SECRETVALUE"));
        assertFalse(equalsForm.getMessage().contains("SECRETVALUE"), equalsForm.getMessage());
        Args.UsageException badValue = assertThrows(Args.UsageException.class,
                () -> parse("--id", "SECRETVALUE").matching("id", null, ID, "a payment id"));
        assertFalse(badValue.getMessage().contains("SECRETVALUE"), badValue.getMessage());
        assertThrows(Args.UsageException.class, () -> parse("stray"));
        assertThrows(Args.UsageException.class, () -> parse("--"));
    }

    @Test
    void missingValueAndDuplicateOptionsAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--base"));
        assertThrows(Args.UsageException.class, () -> parse("--base", "--bad-signature"));
        assertThrows(Args.UsageException.class, () -> parse("--base", "a", "--base", "b"));
        assertThrows(Args.UsageException.class, () -> parse("--bad-signature", "--bad-signature"));
    }
}
