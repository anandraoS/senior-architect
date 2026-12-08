package com.senior.phonerush.support;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tiny regex readers for the flat JSON the API returns (no JSON library is used in these tests). */
public final class JsonText {

    private JsonText() {
    }

    /** The first {@code "field":<integer>} in the text. */
    public static int intField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in: " + json);
        }
        return Integer.parseInt(matcher.group(1));
    }

    /** The first integer {@code field} after {@code "section":{} and before that object ends (objects must not nest). */
    public static int intFieldInSection(String json, String section, String field) {
        Matcher matcher = Pattern.compile(
                "\"" + Pattern.quote(section) + "\":\\{[^}]*?\"" + Pattern.quote(field) + "\":(-?\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no integer field \"" + field + "\" in section \"" + section + "\" of: " + json);
        }
        return Integer.parseInt(matcher.group(1));
    }

    /** The first {@code "field":"<string>"} in the text. */
    public static String stringField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(field) + "\":\"([^\"]*)\"").matcher(json);
        if (!matcher.find()) {
            throw new AssertionError("no string field \"" + field + "\" in: " + json);
        }
        return matcher.group(1);
    }
}
