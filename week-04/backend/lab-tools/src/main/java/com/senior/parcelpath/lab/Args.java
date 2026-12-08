package com.senior.parcelpath.lab;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Tiny strict argument parser of the ParcelPath lab tools. GENERATED / NOT EXECUTED.
 *
 * <p>Two kinds of options, both declared up front (anything else is a usage error): value options {@code --key value}
 * and bare flags {@code --flag}. Each may occur once. A value must exist and must not itself start with {@code --}, so
 * a forgotten value is reported instead of swallowing the next option. {@code --key=value} is not supported.
 *
 * <p>Typed getters apply a default when the option is absent and check ranges when it is present. Every failure is an
 * {@link UsageException} (the {@link Cli} maps it to exit status 2); messages name the option and never echo a rejected
 * text value.
 */
public final class Args {

    private static final Pattern PARCEL_ID = Pattern.compile("^PP-[0-9]{6}$");
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

    /** A command line mistake: the caller prints it with the usage hint and exits with status 2. */
    public static final class UsageException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /** Creates a usage error with a short message. */
        public UsageException(String message) {
            super(message);
        }
    }

    private final Map<String, String> values = new HashMap<>();
    private final Set<String> flags = new HashSet<>();

    private Args() {
    }

    /**
     * Parses {@code argv} against the declared option names (given without the leading dashes).
     *
     * @throws UsageException for an unknown option, a duplicate option, a missing value or a stray argument
     */
    public static Args parse(String[] argv, Set<String> valueKeys, Set<String> flagKeys) {
        Args args = new Args();
        for (int i = 0; i < argv.length; i++) {
            String arg = argv[i];
            if (!arg.startsWith("--") || arg.length() == 2) {
                throw new UsageException("unexpected argument (options start with --)");
            }
            String key = arg.substring(2);
            if (flagKeys.contains(key)) {
                if (!args.flags.add(key)) {
                    throw new UsageException("--" + key + " given twice");
                }
            } else if (valueKeys.contains(key)) {
                if (i + 1 >= argv.length || argv[i + 1].startsWith("--")) {
                    throw new UsageException("--" + key + " needs a value");
                }
                if (args.values.putIfAbsent(key, argv[++i]) != null) {
                    throw new UsageException("--" + key + " given twice");
                }
            } else {
                int equals = key.indexOf('=');
                // never echo anything after '=': it might be a secret typed in the wrong form
                throw new UsageException("unknown option: --" + (equals >= 0 ? key.substring(0, equals) : key));
            }
        }
        return args;
    }

    /** True when the value option {@code key} was given. */
    public boolean has(String key) {
        return values.containsKey(key);
    }

    /** True when the flag {@code key} was given. */
    public boolean flag(String key) {
        return flags.contains(key);
    }

    /** The value of {@code key} or {@code defaultValue} (which may be null). */
    public String string(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    /** The value of {@code key}; a usage error when it was not given. */
    public String required(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new UsageException("--" + key + " is required");
        }
        return value;
    }

    /** The value of {@code key}, which must be one of {@code allowed}, or {@code defaultValue} when absent. */
    public String choice(String key, String defaultValue, String... allowed) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        for (String candidate : allowed) {
            if (candidate.equals(text)) {
                return text;
            }
        }
        throw new UsageException("--" + key + " must be one of " + String.join("|", allowed));
    }

    /** Like {@link #choice} but the option is mandatory. */
    public String requiredChoice(String key, String... allowed) {
        required(key);
        return choice(key, null, allowed);
    }

    /** Integer value of {@code key} restricted to {@code min..max}; the default is returned unchecked when absent. */
    public int integer(String key, int defaultValue, int min, int max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        long value = parseLong(key, text);
        if (value < min || value > max) {
            throw new UsageException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return (int) value;
    }

    /** 64-bit variant of {@link #integer}. */
    public long longValue(String key, long defaultValue, long min, long max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        long value = parseLong(key, text);
        if (value < min || value > max) {
            throw new UsageException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    /** A parcel id ({@code PP-} plus six digits) or {@code defaultValue} when absent. */
    public String parcel(String key, String defaultValue) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        if (!PARCEL_ID.matcher(text).matches()) {
            throw new UsageException("--" + key + " must look like PP-000050");
        }
        return text;
    }

    /**
     * A mandatory identifier-like value ({@code 1..64} characters of {@code A-Za-z0-9._-}). Unlike {@link #parcel} it does not
     * insist on the {@code PP-000000} shape, so that a tool can send a deliberately malformed id (for example {@code PP-12}) to the
     * server and report how the server rejects it.
     */
    public String identifier(String key) {
        String text = required(key);
        if (!IDENTIFIER.matcher(text).matches()) {
            throw new UsageException("--" + key + " must be 1..64 characters of letters, digits, '.', '_' or '-'");
        }
        return text;
    }

    private static long parseLong(String key, String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new UsageException("--" + key + " must be an integer");
        }
    }
}
