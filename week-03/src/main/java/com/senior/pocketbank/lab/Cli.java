package com.senior.pocketbank.lab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tiny strict argument parser shared by the Week 03 lab command-line tools ({@link LoadGenerator} and
 * {@link TransferClient}). GENERATED / NOT EXECUTED: nothing here was compiled or run.
 *
 * <p>Three kinds of options, each declared up front (anything else is rejected):
 * <ul>
 *   <li><b>value options</b> {@code --key value}: at most once; a second occurrence fails ("given twice").</li>
 *   <li><b>flags</b> {@code --flag}: bare switches, at most once.</li>
 *   <li><b>repeatable options</b> {@code --header Name=Value}: may occur many times (at most 50); read them back
 *       with {@link #all(String)} in command-line order.</li>
 * </ul>
 *
 * <p>Rules: every argument must start with {@code --}; a value must exist and must not itself start with {@code --}
 * (so a forgotten value is reported instead of silently swallowing the next option); {@code --key=value} is NOT
 * supported. All failures are {@link IllegalArgumentException}s whose message names the offending option and never
 * echoes a rejected text value, so a secret passed by mistake does not end up in logs. (Out-of-range numbers are
 * echoed: they are digits only.)
 *
 * <p>{@code --help} is handled outside the parser: a tool calls {@link #wantsHelp(String[])} before parsing, prints
 * its usage text on standard output and exits with status 0.
 *
 * <p>Package-level API, deliberately small: {@code parse}, {@code wantsHelp}, {@code has}, {@code required},
 * {@code string}, {@code choice}, {@code integer}, {@code longValue}, {@code flag}, {@code all}.
 */
final class Cli {

    /** Upper bound for occurrences of one repeatable option. */
    private static final int MAX_REPEATS = 50;

    private final Map<String, String> values = new HashMap<>();
    private final Map<String, List<String>> repeated = new HashMap<>();
    private final Set<String> flags = new HashSet<>();
    private final Set<String> repeatableKeys;

    private Cli(Set<String> repeatableKeys) {
        this.repeatableKeys = Set.copyOf(repeatableKeys);
    }

    /** True when {@code --help} (or {@code -h}) appears anywhere on the command line. */
    static boolean wantsHelp(String[] args) {
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                return true;
            }
        }
        return false;
    }

    /** Parses with no repeatable options. */
    static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys) {
        return parse(args, valueKeys, flagKeys, Set.of());
    }

    /**
     * Parses {@code args} against the declared option names (without the leading dashes).
     *
     * @throws IllegalArgumentException for an unknown option, a duplicate non-repeatable option, a missing value or a
     *                                  stray argument
     * @throws IllegalStateException    when the same name is declared in more than one of the three sets (a bug in
     *                                  the calling tool, not a user error)
     */
    static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys, Set<String> repeatableKeys) {
        for (String key : repeatableKeys) {
            if (valueKeys.contains(key) || flagKeys.contains(key)) {
                throw new IllegalStateException("option declared twice: " + key);
            }
        }
        for (String key : flagKeys) {
            if (valueKeys.contains(key)) {
                throw new IllegalStateException("option declared twice: " + key);
            }
        }
        Cli cli = new Cli(repeatableKeys);
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--") || arg.length() == 2) {
                throw new IllegalArgumentException("unexpected argument (options start with --)");
            }
            String key = arg.substring(2);
            if (flagKeys.contains(key)) {
                if (!cli.flags.add(key)) {
                    throw new IllegalArgumentException("--" + key + " given twice");
                }
            } else if (valueKeys.contains(key) || repeatableKeys.contains(key)) {
                if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                    throw new IllegalArgumentException("--" + key + " needs a value");
                }
                String value = args[++i];
                if (repeatableKeys.contains(key)) {
                    List<String> list = cli.repeated.computeIfAbsent(key, k -> new ArrayList<>());
                    if (list.size() >= MAX_REPEATS) {
                        throw new IllegalArgumentException("--" + key + " given more than " + MAX_REPEATS + " times");
                    }
                    list.add(value);
                } else if (cli.values.putIfAbsent(key, value) != null) {
                    throw new IllegalArgumentException("--" + key + " given twice");
                }
            } else {
                // Never echo anything after '=': a mistyped "--admin-token=SECRET" must not reach the terminal or a log.
                int equals = key.indexOf('=');
                throw new IllegalArgumentException("unknown option: --" + (equals >= 0 ? key.substring(0, equals) : key));
            }
        }
        return cli;
    }

    /** True when the value option {@code key} was given. */
    boolean has(String key) {
        return values.containsKey(key);
    }

    /** The value of {@code key}, or {@code defaultValue} (which may be null) when it was not given. */
    String string(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    /** The value of {@code key}; fails with "--key is required" when it was not given. */
    String required(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("--" + key + " is required");
        }
        return value;
    }

    /**
     * The value of {@code key}, which must be exactly one of {@code allowed} (case-sensitive), or {@code defaultValue}
     * (returned unchecked) when absent. The message lists the allowed values and does not echo the rejected one.
     */
    String choice(String key, String defaultValue, String... allowed) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        for (String candidate : allowed) {
            if (candidate.equals(text)) {
                return text;
            }
        }
        throw new IllegalArgumentException("--" + key + " must be one of " + String.join("|", allowed));
    }

    /** Integer value of {@code key} restricted to {@code min..max}; {@code defaultValue} is returned unchecked when absent. */
    int integer(String key, int defaultValue, int min, int max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be an integer");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    /** Like {@link #integer} for 64-bit values (seeds, amounts in minor units); same range check. */
    long longValue(String key, long defaultValue, long min, long max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        long value;
        try {
            value = Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be an integer");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    /** True when the bare flag {@code key} was given. */
    boolean flag(String key) {
        return flags.contains(key);
    }

    /**
     * All occurrences of a repeatable option in command-line order (empty when never given); the list is unmodifiable.
     *
     * @throws IllegalStateException when {@code name} was not declared repeatable in {@code parse} (a bug in the tool)
     */
    List<String> all(String name) {
        if (!repeatableKeys.contains(name)) {
            throw new IllegalStateException("option not declared repeatable: " + name);
        }
        List<String> list = repeated.get(name);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }
}
