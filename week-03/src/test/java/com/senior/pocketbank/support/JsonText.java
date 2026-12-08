package com.senior.pocketbank.support;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tiny readers for the flat JSON the API returns (no JSON library is used in these tests). Objects are assumed to be flat
 * (no nested braces inside array elements) and string values to contain no braces or brackets, which holds for every
 * PocketBank response.
 */
public final class JsonText {

    private JsonText() {
    }

    /** The first {@code "field":<integer>} in the text. */
    public static int intField(String json, String field) {
        return (int) longField(json, field);
    }

    /** The first {@code "field":<integer>} in the text, as a long (money is a long of minor units). */
    public static long longField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in: " + json);
        }
        return Long.parseLong(matcher.group(1));
    }

    /** The first {@code "field":true|false} in the text. */
    public static boolean boolField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":(true|false)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no boolean field \"" + field + "\" in: " + json);
        }
        return Boolean.parseBoolean(matcher.group(1));
    }

    /** The first {@code "field":"<string>"} in the text. */
    public static String stringField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":\"([^\"]*)\"").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no string field \"" + field + "\" in: " + json);
        }
        return matcher.group(1);
    }

    /** The first integer {@code field} inside {@code "section":{...}} (the section object must not nest further). */
    public static int intFieldInSection(String json, String section, String field) {
        Matcher matcher = Pattern.compile(
                "\"" + Pattern.quote(section) + "\":\\{[^}]*?\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in section \"" + section + "\" of: " + json);
        }
        return Integer.parseInt(matcher.group(1));
    }

    /** The text without {@code "name":[ ... ]} so top-level fields can be read without array elements shadowing them. */
    public static String withoutArray(String json, String name) {
        int start = json.indexOf("\"" + name + "\":[");
        if (start < 0) {
            throw new AssertionError("no array \"" + name + "\" in: " + json);
        }
        int end = json.indexOf(']', start);
        if (end < 0) {
            throw new AssertionError("array \"" + name + "\" is not closed in: " + json);
        }
        return json.substring(0, start) + json.substring(end + 1);
    }

    /**
     * The flat objects of an array: the array named {@code arrayName}, or the top-level array when {@code arrayName} is
     * null.
     */
    public static List<String> arrayObjects(String json, String arrayName) {
        int start;
        if (arrayName == null) {
            start = json.indexOf('[');
        } else {
            int named = json.indexOf("\"" + arrayName + "\":[");
            start = named < 0 ? -1 : json.indexOf('[', named);
        }
        if (start < 0) {
            throw new AssertionError("no array " + (arrayName == null ? "" : "\"" + arrayName + "\" ") + "in: " + json);
        }
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int objectStart = -1;
        for (int i = start + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                if (depth == 0) {
                    objectStart = i;
                }
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    objects.add(json.substring(objectStart, i + 1));
                }
            } else if (c == ']' && depth == 0) {
                break;
            }
        }
        return objects;
    }
}
