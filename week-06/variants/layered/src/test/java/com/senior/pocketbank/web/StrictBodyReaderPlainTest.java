package com.senior.pocketbank.web;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.config.AppConfig;

/**
 * Plain tests of the strict body reader (no Spring context, no HTTP server, no framework import in this file; the
 * reader is built with the same strict mapper the application uses). They pin the contract rules that the web layer owns:
 * a wrong media type is 415, and every body problem is 400 {@code invalid_request}.
 */
class StrictBodyReaderPlainTest {

    private final StrictBodyReader reader = new StrictBodyReader(AppConfig.newStrictMapper());

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String body(String from, String to, String amount) {
        return "{\"fromAccount\":" + from + ",\"toAccount\":" + to + ",\"amountMinor\":" + amount + "}";
    }

    private void assertInvalidRequest(String label, String json) {
        ApiException e = assertThrows(ApiException.class, () -> reader.parseTransferRequest(utf8(json)), label);
        assertEquals(400, e.error().status(), label);
        assertEquals("invalid_request", e.error().error(), label);
    }

    private static void assertUnsupportedMediaType(String contentType) {
        ApiException e = assertThrows(ApiException.class, () -> StrictBodyReader.requireJsonContentType(contentType),
                String.valueOf(contentType));
        assertEquals(415, e.error().status(), String.valueOf(contentType));
        assertEquals("unsupported_media_type", e.error().error(), String.valueOf(contentType));
    }

    @Test
    void aValidBodyIsParsed() {
        TransferRequest request = reader.parseTransferRequest(utf8(body("\"ACC-A\"", "\"ACC-B\"", "10000")));
        assertEquals("ACC-A", request.fromAccount());
        assertEquals("ACC-B", request.toAccount());
        assertEquals(10000L, request.amountMinor());
    }

    @Test
    void fieldOrderAndWhitespaceDoNotMatter() {
        String json = "{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }";
        TransferRequest request = reader.parseTransferRequest(utf8(json));
        assertEquals(new TransferRequest("ACC-A", "ACC-B", 10000L), request);
    }

    @Test
    void amountsThatAreNotIntegersFittingALongAreInvalid() {
        assertInvalidRequest("string amount", body("\"ACC-A\"", "\"ACC-B\"", "\"10000\""));
        assertInvalidRequest("fractional amount", body("\"ACC-A\"", "\"ACC-B\"", "100.5"));
        assertInvalidRequest("exponent amount", body("\"ACC-A\"", "\"ACC-B\"", "1e3"));
        assertInvalidRequest("20 digit amount", body("\"ACC-A\"", "\"ACC-B\"", "99999999999999999999"));
        assertInvalidRequest("just beyond long", body("\"ACC-A\"", "\"ACC-B\"", "9223372036854775808"));
        assertInvalidRequest("boolean amount", body("\"ACC-A\"", "\"ACC-B\"", "true"));
        assertInvalidRequest("null amount", body("\"ACC-A\"", "\"ACC-B\"", "null"));
        assertInvalidRequest("array amount", body("\"ACC-A\"", "\"ACC-B\"", "[10000]"));
    }

    @Test
    void longBoundariesAreParsedSoTheRangeRuleCanAnswerInvalidAmount() {
        assertEquals(Long.MIN_VALUE,
                reader.parseTransferRequest(utf8(body("\"ACC-A\"", "\"ACC-B\"", "-9223372036854775808"))).amountMinor());
        assertEquals(Long.MAX_VALUE,
                reader.parseTransferRequest(utf8(body("\"ACC-A\"", "\"ACC-B\"", "9223372036854775807"))).amountMinor());
    }

    @Test
    void accountIdsThatAreNotStringsAreInvalid() {
        assertInvalidRequest("numeric fromAccount", body("5", "\"ACC-B\"", "10000"));
        assertInvalidRequest("null toAccount", body("\"ACC-A\"", "null", "10000"));
        assertInvalidRequest("object fromAccount", body("{}", "\"ACC-B\"", "10000"));
    }

    @Test
    void anIdThatDoesNotMatchTheAccountPatternIsStillParsed() {
        // The service answers 404 account_not_found for it, after the amount and same-account checks.
        TransferRequest request = reader.parseTransferRequest(utf8(body("\"bad_id\"", "\"ACC-B\"", "100")));
        assertEquals("bad_id", request.fromAccount());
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
        String valid = body("\"ACC-A\"", "\"ACC-B\"", "10000");
        assertInvalidRequest("second object", valid + " {}");
        assertInvalidRequest("garbage", valid + " x");
        assertInvalidRequest("twice", valid + valid);
    }

    @Test
    void unknownPropertiesAreInvalid() {
        assertInvalidRequest("extra", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalidRequest("misspelled", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amount\":1}");
    }

    @Test
    void duplicatePropertiesAreInvalid() {
        assertInvalidRequest("duplicate from",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("duplicate amount",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
    }

    @Test
    void missingFieldsAreInvalid() {
        assertInvalidRequest("no from", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("no to", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalidRequest("no amount", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalidRequest("empty object", "{}");
    }

    @Test
    void emptyAndNonObjectBodiesAreInvalid() {
        assertInvalidRequest("empty", "");
        assertInvalidRequest("whitespace", "   ");
        assertInvalidRequest("array", "[]");
        assertInvalidRequest("number", "12");
        assertInvalidRequest("null", "null");
        assertInvalidRequest("string", "\"text\"");
    }

    @Test
    void bytesThatAreNotUtf8AreInvalid() {
        byte[] bad = new byte[] {'{', (byte) 0xC3, (byte) 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> reader.parseTransferRequest(bad));
        assertEquals("invalid_request", e.error().error());
    }

    @Test
    void onlyApplicationJsonInUtf8IsAccepted() {
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json;charset=UTF-8"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("Application/JSON; charset=utf-8"));
        assertUnsupportedMediaType(null);
        assertUnsupportedMediaType("text/plain");
        assertUnsupportedMediaType("application/xml");
        assertUnsupportedMediaType("application/jsonx");
        assertUnsupportedMediaType("application/json; charset=ISO-8859-1");
        assertUnsupportedMediaType("application/json; charset=UTF-16");
        assertUnsupportedMediaType("application/json; charset=no-such-charset");
        assertUnsupportedMediaType("###");
    }
}
