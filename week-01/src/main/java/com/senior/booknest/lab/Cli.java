package com.senior.booknest.lab;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Tiny strict argument parser for the lab command-line tools: {@code --key value} options and bare
 * {@code --flag} switches. Unknown options, missing values and out-of-range numbers fail with a clear message.
 */
final class Cli {

    private final Map<String, String> values = new HashMap<>();
    private final Set<String> flags = new HashSet<>();

    private Cli() {
    }

    static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys) {
        Cli cli = new Cli();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("unexpected argument: " + arg);
            }
            String key = arg.substring(2);
            if (flagKeys.contains(key)) {
                cli.flags.add(key);
            } else if (valueKeys.contains(key)) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException("--" + key + " needs a value");
                }
                cli.values.put(key, args[++i]);
            } else {
                throw new IllegalArgumentException("unknown option: --" + key);
            }
        }
        return cli;
    }

    String string(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    int integer(String key, int defaultValue, int min, int max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be an integer, was: " + text);
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    boolean flag(String key) {
        return flags.contains(key);
    }
}
