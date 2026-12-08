package com.senior.payplay.core;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A deliberately tiny strict parser for one shape: a flat JSON object whose values are all strings.
 *
 * <p>Why not a JSON library here: the core stays free of web-layer dependencies, and the webhook body is
 * attacker-controlled input, so the parser rejects everything that is not exactly that shape: invalid
 * UTF-8, duplicate keys, non-string values, nesting, control characters in strings, trailing content.
 * Every rejection is an {@link IllegalArgumentException}; the caller maps it to 400 invalid_webhook.
 */
final class StrictJson {

    private StrictJson() {
    }

    static Map<String, String> parseStringObject(byte[] raw) {
        if (raw == null) {
            throw new IllegalArgumentException("empty body");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(raw)).toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("invalid UTF-8");
        }
        return new Parser(text).parse();
    }

    private static final class Parser {

        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        Map<String, String> parse() {
            Map<String, String> result = new LinkedHashMap<>();
            skipWhitespace();
            expect('{');
            skipWhitespace();
            if (peek() == '}') {
                i++;
            } else {
                while (true) {
                    skipWhitespace();
                    String key = readString();
                    skipWhitespace();
                    expect(':');
                    skipWhitespace();
                    String value = readString();
                    if (result.put(key, value) != null) {
                        throw new IllegalArgumentException("duplicate key");
                    }
                    skipWhitespace();
                    char c = next();
                    if (c == '}') {
                        break;
                    }
                    if (c != ',') {
                        throw new IllegalArgumentException("expected , or }");
                    }
                }
            }
            skipWhitespace();
            if (i != s.length()) {
                throw new IllegalArgumentException("trailing content");
            }
            return result;
        }

        private String readString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') {
                    return sb.toString();
                }
                if (c < 0x20) {
                    throw new IllegalArgumentException("control character in string");
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char e = next();
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> sb.append(readUnicodeEscape());
                    default -> throw new IllegalArgumentException("bad escape");
                }
            }
        }

        private char readUnicodeEscape() {
            int value = 0;
            for (int k = 0; k < 4; k++) {
                int digit = Character.digit(next(), 16);
                if (digit < 0) {
                    throw new IllegalArgumentException("bad unicode escape");
                }
                value = value * 16 + digit;
            }
            return (char) value;
        }

        private void skipWhitespace() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    i++;
                } else {
                    return;
                }
            }
        }

        private char peek() {
            if (i >= s.length()) {
                throw new IllegalArgumentException("unexpected end");
            }
            return s.charAt(i);
        }

        private char next() {
            char c = peek();
            i++;
            return c;
        }

        private void expect(char c) {
            if (next() != c) {
                throw new IllegalArgumentException("expected " + c);
            }
        }
    }
}
