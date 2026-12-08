package com.senior.parcelpath.lab;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the strict argument parser. GENERATED / NOT EXECUTED. */
class ArgsTest {

    private static final Set<String> VALUES = Set.of("base", "requests", "mode", "parcel", "big");
    private static final Set<String> FLAGS = Set.of("mutate");

    private static Args parse(String... argv) {
        return Args.parse(argv, VALUES, FLAGS);
    }

    @Test
    void defaultsApplyWhenAbsent() {
        Args args = parse();
        assertEquals(200, args.integer("requests", 200, 1, 1000));
        assertEquals("x", args.string("base", "x"));
        assertNull(args.string("base", null));
        assertEquals("PP-000001", args.parcel("parcel", "PP-000001"));
        assertEquals("h1-new", args.choice("mode", "h1-new", "h1-new", "h2c"));
        assertEquals(5L, args.longValue("big", 5L, 1L, 10L));
        assertFalse(args.flag("mutate"));
        assertFalse(args.has("base"));
    }

    @Test
    void valuesAndFlagsAreParsed() {
        Args args = parse("--base", "http://127.0.0.1:20401", "--requests", "50", "--mutate", "--mode", "h2c",
                "--parcel", "PP-000050", "--big", "9000000000");
        assertTrue(args.has("base"));
        assertEquals("http://127.0.0.1:20401", args.required("base"));
        assertEquals(50, args.integer("requests", 200, 1, 1000));
        assertTrue(args.flag("mutate"));
        assertEquals("h2c", args.choice("mode", null, "h1-new", "h2c"));
        assertEquals("PP-000050", args.parcel("parcel", null));
        assertEquals(9_000_000_000L, args.longValue("big", 0, 0, 10_000_000_000L));
    }

    @Test
    void outOfRangeAndNonNumericValuesAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--requests", "0").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "1001").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "ten").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--big", "11").longValue("big", 5, 1, 10));
        assertEquals(1000, parse("--requests", "1000").integer("requests", 200, 1, 1000));
        assertEquals(1, parse("--requests", "1").integer("requests", 200, 1, 1000));
    }

    @Test
    void unknownOptionIsAUsageErrorAndDoesNotEchoTheValue() {
        Args.UsageException unknown = assertThrows(Args.UsageException.class, () -> parse("--nope", "1"));
        assertTrue(unknown.getMessage().contains("--nope"));
        Args.UsageException equalsForm = assertThrows(Args.UsageException.class, () -> parse("--base=SECRETVALUE"));
        assertFalse(equalsForm.getMessage().contains("SECRETVALUE"), equalsForm.getMessage());
        assertThrows(Args.UsageException.class, () -> parse("stray"));
        assertThrows(Args.UsageException.class, () -> parse("--"));
    }

    @Test
    void missingValueIsAUsageError() {
        assertThrows(Args.UsageException.class, () -> parse("--base"));
        assertThrows(Args.UsageException.class, () -> parse("--base", "--mutate"));
    }

    @Test
    void duplicateOptionsAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--base", "a", "--base", "b"));
        assertThrows(Args.UsageException.class, () -> parse("--mutate", "--mutate"));
    }

    @Test
    void requiredAndChoiceAndParcelAreChecked() {
        assertThrows(Args.UsageException.class, () -> parse().required("base"));
        assertThrows(Args.UsageException.class, () -> parse("--mode", "bogus").choice("mode", null, "h1-new", "h2c"));
        assertThrows(Args.UsageException.class, () -> parse().requiredChoice("mode", "h1-new", "h2c"));
        assertEquals("h2c", parse("--mode", "h2c").requiredChoice("mode", "h1-new", "h2c"));
        assertThrows(Args.UsageException.class, () -> parse("--parcel", "PP-1").parcel("parcel", null));
        assertThrows(Args.UsageException.class, () -> parse("--parcel", "pp-000001").parcel("parcel", null));
    }
}
