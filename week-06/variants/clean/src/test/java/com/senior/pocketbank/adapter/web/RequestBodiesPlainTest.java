package com.senior.pocketbank.adapter.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

/**
 * Plain test (no Spring, no servlet) of the web adapter's request-shape rules: media type, strict JSON, field types. These
 * are the rules of the contract that the shared black-box suite also checks over HTTP; here they run in milliseconds.
 */
class RequestBodiesPlainTest {

    private final JsonMapper mapper = WebJson.newMapper();

    private static final String VALID =
            "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}";

    private RequestBodies.TransferBody parse(String json) {
        return RequestBodies.parseTransfer(mapper, json.getBytes(StandardCharsets.UTF_8));
    }

    private void assertInvalidRequest(String label, String json) {
        ApiException e = assertThrows(ApiException.class, () -> parse(json), label);
        assertEquals(400, e.error().status(), label);
        assertEquals("invalid_request", e.error().error(), label);
    }

    private static void assertUnsupportedMediaType(String contentType) {
        ApiException e = assertThrows(ApiException.class, () -> RequestBodies.requireJsonContentType(contentType),
                "content type " + contentType);
        assertEquals(415, e.error().status());
        assertEquals("unsupported_media_type", e.error().error());
    }

    @Test
    void validBodyYieldsTheThreeFields() {
        RequestBodies.TransferBody body = parse(VALID);
        assertEquals("ACC-A", body.fromAccount());
        assertEquals("ACC-B", body.toAccount());
        assertEquals(10_000L, body.amountMinor());
    }

    @Test
    void fieldOrderAndWhitespaceDoNotMatter() {
        RequestBodies.TransferBody body = parse("{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }");
        assertEquals(new RequestBodies.TransferBody("ACC-A", "ACC-B", 10_000L), body);
    }

    @Test
    void valuesOfTheWrongKindOfNumberAreNotJudgedHere() {
        assertEquals(-5L, parse("{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":-5}").amountMinor());
        assertEquals(Long.MIN_VALUE,
                parse("{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":-9223372036854775808}").amountMinor());
    }

    @Test
    void emptyAndBlankBodiesAreInvalid() {
        assertInvalidRequest("empty", "");
        assertInvalidRequest("blank", "   ");
    }

    @Test
    void malformedJsonIsInvalid() {
        assertInvalidRequest("truncated", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalidRequest("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
    }

    @Test
    void trailingTokensAreInvalid() {
        assertInvalidRequest("second object", VALID + " {}");
        assertInvalidRequest("garbage", VALID + " x");
        assertInvalidRequest("written twice", VALID + VALID);
    }

    @Test
    void duplicatePropertiesAreInvalid() {
        assertInvalidRequest("duplicate fromAccount",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("duplicate amountMinor",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
    }

    @Test
    void unknownPropertiesAreInvalid() {
        assertInvalidRequest("extra", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalidRequest("misspelled", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amount\":1}");
    }

    @Test
    void missingFieldsAreInvalid() {
        assertInvalidRequest("no from", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("no to", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalidRequest("no amount", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalidRequest("empty object", "{}");
    }

    @Test
    void amountMustBeAnIntegralNumberThatFitsALong() {
        String[] bad = {"\"10000\"", "100.5", "100.0", "1e3", "99999999999999999999", "9223372036854775808", "true", "null", "[10000]"};
        for (String amount : bad) {
            assertInvalidRequest("amount " + amount,
                    "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":" + amount + "}");
        }
    }

    @Test
    void accountsMustBeStrings() {
        for (String value : new String[] {"5", "null", "{}", "true", "[\"ACC-A\"]"}) {
            assertInvalidRequest("fromAccount " + value,
                    "{\"fromAccount\":" + value + ",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
            assertInvalidRequest("toAccount " + value,
                    "{\"fromAccount\":\"ACC-A\",\"toAccount\":" + value + ",\"amountMinor\":10000}");
        }
    }

    @Test
    void nonObjectBodiesAreInvalid() {
        for (String body : new String[] {"[]", "12", "null", "\"text\"", "true"}) {
            assertInvalidRequest("body " + body, body);
        }
    }

    @Test
    void bytesThatAreNotUtf8AreInvalid() {
        byte[] broken = {'{', (byte) 0xC3, 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> RequestBodies.parseTransfer(mapper, broken));
        assertEquals("invalid_request", e.error().error());
    }

    @Test
    void jsonMediaTypeIsAcceptedWithOrWithoutUtf8Charset() {
        RequestBodies.requireJsonContentType("application/json");
        RequestBodies.requireJsonContentType("application/json; charset=UTF-8");
        RequestBodies.requireJsonContentType("Application/JSON;charset=utf-8");
        RequestBodies.requireJsonContentType("application/json; charset=\"utf-8\"");
    }

    @Test
    void otherMediaTypesAndCharsetsAreUnsupported() {
        assertUnsupportedMediaType(null);
        assertUnsupportedMediaType("text/plain");
        assertUnsupportedMediaType("application/xml");
        assertUnsupportedMediaType("application/jsonx");
        assertUnsupportedMediaType("application/json; charset=ISO-8859-1");
        assertUnsupportedMediaType("");
    }

    @Test
    void bodyOverTheLimitIsInvalidAndAtTheLimitIsRead() throws IOException {
        byte[] atLimit = new byte[RequestBodies.MAX_BODY_BYTES];
        assertEquals(RequestBodies.MAX_BODY_BYTES, RequestBodies.readLimited(new ByteArrayInputStream(atLimit)).length);
        byte[] tooLarge = new byte[RequestBodies.MAX_BODY_BYTES + 1];
        ApiException e = assertThrows(ApiException.class, () -> RequestBodies.readLimited(new ByteArrayInputStream(tooLarge)));
        assertEquals("invalid_request", e.error().error());
    }
}
