package com.senior.pocketbank.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the strict request reading and the media-type check of the web adapter (no Spring, no HTTP). Every
 * malformed shape of the contract table must end as 400 invalid_request; a wrong media type as 415. GENERATED /
 * NOT EXECUTED.
 */
class TransferRequestParserPlainTest {

    private final TransferRequestParser parser = new TransferRequestParser(StrictJsonMapper.create());

    private TransferMoneyUseCase.Command parse(String json) {
        return parser.parse(json.getBytes(StandardCharsets.UTF_8), "key-parser-0001");
    }

    private void assertInvalid(String label, String json) {
        ApiException e = assertThrows(ApiException.class, () -> parse(json), label);
        assertEquals(400, e.status(), label);
        assertEquals("invalid_request", e.code(), label);
    }

    private static String body(String from, String to, String amount) {
        return "{\"fromAccount\":" + from + ",\"toAccount\":" + to + ",\"amountMinor\":" + amount + "}";
    }

    @Test
    void aValidBodyBecomesACommand() {
        TransferMoneyUseCase.Command command = parse(body("\"ACC-A\"", "\"ACC-B\"", "10000"));
        assertEquals("key-parser-0001", command.idempotencyKey());
        assertEquals("ACC-A", command.fromAccount());
        assertEquals("ACC-B", command.toAccount());
        assertEquals(10_000L, command.amountMinor());
    }

    @Test
    void fieldOrderAndWhitespaceDoNotMatter() {
        TransferMoneyUseCase.Command command =
                parse("{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }");
        assertEquals("ACC-A", command.fromAccount());
        assertEquals(10_000L, command.amountMinor());
    }

    @Test
    void aMissingKeyIsPassedThroughUnjudged() {
        TransferMoneyUseCase.Command command = parser.parse(
                body("\"ACC-A\"", "\"ACC-B\"", "5").getBytes(StandardCharsets.UTF_8), null);
        assertNull(command.idempotencyKey(), "the use case, not the parser, rejects a missing key");
    }

    @Test
    void amountsThatAreNotIntegersFittingALongAreRejected() {
        assertInvalid("string", body("\"ACC-A\"", "\"ACC-B\"", "\"10000\""));
        assertInvalid("fraction", body("\"ACC-A\"", "\"ACC-B\"", "100.5"));
        assertInvalid("exponent", body("\"ACC-A\"", "\"ACC-B\"", "1e3"));
        assertInvalid("20 digits", body("\"ACC-A\"", "\"ACC-B\"", "99999999999999999999"));
        assertInvalid("just beyond long", body("\"ACC-A\"", "\"ACC-B\"", "9223372036854775808"));
        assertInvalid("boolean", body("\"ACC-A\"", "\"ACC-B\"", "true"));
        assertInvalid("null", body("\"ACC-A\"", "\"ACC-B\"", "null"));
        assertInvalid("array", body("\"ACC-A\"", "\"ACC-B\"", "[10000]"));
    }

    @Test
    void longMinValueIsParsedSoThatTheDomainCanRejectItAsInvalidAmount() {
        assertEquals(Long.MIN_VALUE, parse(body("\"ACC-A\"", "\"ACC-B\"", "-9223372036854775808")).amountMinor());
    }

    @Test
    void wrongTypedAccountsAreRejected() {
        assertInvalid("numeric from", body("5", "\"ACC-B\"", "10000"));
        assertInvalid("null to", body("\"ACC-A\"", "null", "10000"));
        assertInvalid("object from", body("{}", "\"ACC-B\"", "10000"));
    }

    @Test
    void unknownPropertiesAreRejected() {
        assertInvalid("extra", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalid("misspelled", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":1,\"amount\":1}");
    }

    @Test
    void missingPropertiesAreRejected() {
        assertInvalid("no from", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalid("no to", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalid("no amount", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalid("empty object", "{}");
    }

    @Test
    void duplicatePropertiesAreRejected() {
        assertInvalid("duplicate from",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalid("duplicate amount",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
    }

    @Test
    void trailingTokensAreRejected() {
        String valid = body("\"ACC-A\"", "\"ACC-B\"", "10000");
        assertInvalid("second object", valid + " {}");
        assertInvalid("garbage", valid + " x");
        assertInvalid("written twice", valid + valid);
    }

    @Test
    void malformedJsonIsRejected() {
        assertInvalid("truncated", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalid("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalid("not json", "not json");
        assertInvalid("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
    }

    @Test
    void emptyAndNonObjectBodiesAreRejected() {
        assertInvalid("empty", "");
        assertInvalid("blank", "   ");
        assertInvalid("array", "[]");
        assertInvalid("number", "12");
        assertInvalid("null", "null");
        assertInvalid("string", "\"text\"");
    }

    @Test
    void invalidUtf8IsRejected() {
        byte[] bad = {'{', (byte) 0xC3, (byte) 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> parser.parse(bad, "key-parser-0001"));
        assertEquals("invalid_request", e.code());
    }

    @Test
    void jsonMediaTypesAreAccepted() {
        TransferRequestParser.requireJsonContentType("application/json");
        TransferRequestParser.requireJsonContentType("application/json; charset=UTF-8");
        TransferRequestParser.requireJsonContentType("Application/JSON;charset=utf-8");
        TransferRequestParser.requireJsonContentType("application/json; charset=\"utf-8\"");
    }

    @Test
    void otherMediaTypesAndCharsetsAreRefusedWith415() {
        for (String bad : new String[] {null, "text/plain", "application/xml", "application/json; charset=ISO-8859-1",
                "application/jsonx", "", "multipart/form-data"}) {
            ApiException e = assertThrows(ApiException.class, () -> TransferRequestParser.requireJsonContentType(bad),
                    "content type " + bad);
            assertEquals(415, e.status());
            assertEquals("unsupported_media_type", e.code());
        }
    }
}
