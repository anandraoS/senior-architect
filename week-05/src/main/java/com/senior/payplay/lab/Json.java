package com.senior.payplay.lab;

/**
 * Minimal JSON helpers of the lab tool, written by hand because the tool may use JDK classes only (no Jackson).
 * GENERATED / NOT EXECUTED.
 *
 * <p><b>Reading.</b> {@link #stringValue} and {@link #integerValue} look for a TOP-LEVEL property of one JSON object
 * with a small hand-written scanner (no regular expressions): it walks the text once, tracks string state (including
 * backslash escapes) and nesting depth of braces and brackets, and only compares keys found at depth 1. A key that
 * appears inside a nested object or an array is therefore never returned. Limits, on purpose: the text is not
 * validated (a malformed document may give a wrong answer or null, never an exception); when a key occurs twice the
 * first occurrence wins; {@code \}u escapes are decoded one UTF-16 unit at a time; numbers are only recognised when
 * they are integers that fit a {@code long} (a fraction or exponent gives null); a value of another type (object,
 * array, boolean, null) gives null for both getters.
 *
 * <p><b>Writing.</b> {@link #quote} escapes a Java string as a JSON string literal; the request bodies of the tool are
 * built by plain string concatenation around it. Because every inserted text goes through {@code quote}, a value can
 * never break out of its string.
 */
final class Json {

    private Json() {
    }

    /** The top-level string property {@code key} of {@code json}, or null when absent or not a string. */
    static String stringValue(String json, String key) {
        if (json == null) {
            return null;
        }
        int at = valueStart(json, key);
        if (at < 0 || at >= json.length() || json.charAt(at) != '"') {
            return null;
        }
        int end = stringEnd(json, at);
        if (end < 0) {
            return null;
        }
        return decode(json, at + 1, end);
    }

    /** The top-level integer property {@code key} of {@code json}, or null when absent or not an integer. */
    static Long integerValue(String json, String key) {
        if (json == null) {
            return null;
        }
        int at = valueStart(json, key);
        if (at < 0) {
            return null;
        }
        int end = at;
        while (end < json.length() && (json.charAt(end) == '-' || (json.charAt(end) >= '0' && json.charAt(end) <= '9'))) {
            end++;
        }
        if (end == at) {
            return null;
        }
        if (end < json.length()) {
            char next = json.charAt(end);
            if (next == '.' || next == 'e' || next == 'E') {
                return null;
            }
        }
        try {
            return Long.parseLong(json.substring(at, end));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** {@code text} as a quoted JSON string literal (null becomes the literal {@code null}). */
    static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(text.length() + 2);
        sb.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Index of the first character of the value of the top-level {@code key}, or -1. */
    private static int valueStart(String json, String key) {
        int n = json.length();
        int i = skipWhitespace(json, 0);
        if (i >= n || json.charAt(i) != '{') {
            return -1;
        }
        i++;
        int depth = 1;
        while (i < n) {
            char c = json.charAt(i);
            if (c == '"') {
                int end = stringEnd(json, i);
                if (end < 0) {
                    return -1;
                }
                if (depth == 1) {
                    int after = skipWhitespace(json, end + 1);
                    if (after < n && json.charAt(after) == ':') {
                        if (decode(json, i + 1, end).equals(key)) {
                            return skipWhitespace(json, after + 1);
                        }
                        i = after + 1;
                        continue;
                    }
                }
                i = end + 1;
            } else if (c == '{' || c == '[') {
                depth++;
                i++;
            } else if (c == '}' || c == ']') {
                depth--;
                if (depth == 0) {
                    return -1;
                }
                i++;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static int skipWhitespace(String json, int from) {
        int i = from;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        return i;
    }

    /** Index of the closing quote of the string starting at {@code open}, or -1 when it never closes. */
    private static int stringEnd(String json, int open) {
        int i = open + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == '"') {
                return i;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static String decode(String json, int from, int to) {
        StringBuilder sb = new StringBuilder(to - from);
        int i = from;
        while (i < to) {
            char c = json.charAt(i);
            if (c != '\\' || i + 1 >= to) {
                sb.append(c);
                i++;
                continue;
            }
            char e = json.charAt(i + 1);
            i += 2;
            switch (e) {
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> {
                    if (i + 4 <= to) {
                        try {
                            sb.append((char) Integer.parseInt(json.substring(i, i + 4), 16));
                            i += 4;
                        } catch (NumberFormatException ex) {
                            sb.append("\\u");
                        }
                    } else {
                        sb.append("\\u");
                    }
                }
                default -> sb.append(e);   // \" \\ \/ and any unknown escape: the escaped character itself
            }
        }
        return sb.toString();
    }
}
