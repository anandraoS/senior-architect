package com.senior.fulfilment.api;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.fulfilment.domain.Shipment;

import tools.jackson.databind.json.JsonMapper;

/** Plain test (no Spring) of the strict request reader: media type, body size, JSON syntax and shape. */
class StrictBodyReaderPlainTest {

    private static final JsonMapper MAPPER = ApiJson.newMapper();

    private static StrictBodyReader.ShipmentBody parse(String json) {
        return StrictBodyReader.parseShipment(MAPPER, json.getBytes(StandardCharsets.UTF_8));
    }

    private static void assertInvalid(String json) {
        ApiException e = assertThrows(ApiException.class, () -> parse(json), json);
        assertEquals(400, e.error().status(), json);
        assertEquals("invalid_request", e.error().code(), json);
    }

    private static void assertUnsupported(String contentType) {
        ApiException e = assertThrows(ApiException.class, () -> StrictBodyReader.requireJsonContentType(contentType),
                String.valueOf(contentType));
        assertEquals(415, e.error().status());
        assertEquals("unsupported_media_type", e.error().code());
    }

    @Test
    void aWellFormedBodyIsReadWithItsLinesInOrder() {
        StrictBodyReader.ShipmentBody body = parse(
                "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2},{\"productId\":\"P2\",\"quantity\":1}]}");
        assertEquals("ORD-000001", body.orderId());
        assertEquals(List.of(new Shipment.Line("P1", 2), new Shipment.Line("P2", 1)), body.lines());
    }

    @Test
    void valuesAreNotJudgedByTheReaderOnlyTheShape() {
        // an empty line list, a zero quantity and a malformed id are the domain's decision, not the reader's
        StrictBodyReader.ShipmentBody empty = parse("{\"orderId\":\"nonsense\",\"lines\":[]}");
        assertEquals("nonsense", empty.orderId());
        assertEquals(List.of(), empty.lines());
        assertEquals(0, parse("{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":0}]}")
                .lines().get(0).quantity());
    }

    @Test
    void malformedJsonEmptyAndNonObjectBodiesAreInvalidRequest() {
        assertInvalid("");
        assertInvalid("   ");
        assertInvalid("{");
        assertInvalid("{\"orderId\":");
        assertInvalid("not json");
        assertInvalid("[]");
        assertInvalid("null");
        assertInvalid("\"ORD-000001\"");
        assertInvalid("42");
    }

    @Test
    void trailingTokensAreInvalidRequest() {
        String good = "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2}]}";
        assertDoesNotThrow(() -> {
            parse(good);
        });
        assertInvalid(good + "{}");
        assertInvalid(good + " garbage");
        assertInvalid(good + good);
    }

    @Test
    void duplicatePropertiesAreInvalidRequest() {
        assertInvalid("{\"orderId\":\"ORD-000001\",\"orderId\":\"ORD-000002\",\"lines\":[]}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"productId\":\"P2\",\"quantity\":1}]}");
    }

    @Test
    void unknownAndMissingPropertiesAreInvalidRequest() {
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[],\"extra\":1}");
        assertInvalid("{\"lines\":[]}");
        assertInvalid("{\"orderId\":\"ORD-000001\"}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1,\"note\":\"x\"}]}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\"}]}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[{\"quantity\":1}]}");
    }

    @Test
    void wrongTypesAreInvalidRequest() {
        assertInvalid("{\"orderId\":1,\"lines\":[]}");
        assertInvalid("{\"orderId\":null,\"lines\":[]}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":{}}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":null}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[1]}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[null]}");
        assertInvalid("{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":5,\"quantity\":1}]}");
    }

    @Test
    void quantityMustBeAnIntegralNumberThatFitsAnInt() {
        String prefix = "{\"orderId\":\"ORD-000001\",\"lines\":[{\"productId\":\"P1\",\"quantity\":";
        String suffix = "}]}";
        assertInvalid(prefix + "\"2\"" + suffix);
        assertInvalid(prefix + "2.5" + suffix);
        assertInvalid(prefix + "2.0" + suffix);
        assertInvalid(prefix + "1e2" + suffix);
        assertInvalid(prefix + "true" + suffix);
        assertInvalid(prefix + "null" + suffix);
        assertInvalid(prefix + "3000000000" + suffix);
        assertInvalid(prefix + "99999999999999999999999" + suffix);
        assertEquals(2, parse(prefix + "2" + suffix).lines().get(0).quantity());
        assertEquals(-3, parse(prefix + "-3" + suffix).lines().get(0).quantity());
    }

    @Test
    void invalidUtf8BytesAreInvalidRequest() {
        byte[] bytes = new byte[] {'{', (byte) 0xC3, (byte) 0x28, '}'};
        ApiException e = assertThrows(ApiException.class, () -> StrictBodyReader.parseShipment(MAPPER, bytes));
        assertEquals("invalid_request", e.error().code());
    }

    @Test
    void jsonContentTypeIsAcceptedWithAbsentOrUtf8Charset() {
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("Application/JSON"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json; charset=utf-8"));
        assertDoesNotThrow(() -> StrictBodyReader.requireJsonContentType("application/json;charset=\"UTF-8\""));
    }

    @Test
    void otherMediaTypesAndCharsetsAreUnsupported() {
        assertUnsupported(null);
        assertUnsupported("");
        assertUnsupported("text/plain");
        assertUnsupported("application/x-www-form-urlencoded");
        assertUnsupported("application/jsonx");
        assertUnsupported("application/json; charset=iso-8859-1");
        assertUnsupported("application/json; charset=utf-16");
    }

    @Test
    void bodiesUpToTheLimitAreReadAndLargerOnesAreInvalidRequest() throws IOException {
        byte[] atLimit = new byte[StrictBodyReader.MAX_BODY_BYTES];
        assertEquals(StrictBodyReader.MAX_BODY_BYTES, StrictBodyReader.readLimited(new ByteArrayInputStream(atLimit)).length);
        byte[] over = new byte[StrictBodyReader.MAX_BODY_BYTES + 1];
        ApiException e = assertThrows(ApiException.class, () -> StrictBodyReader.readLimited(new ByteArrayInputStream(over)));
        assertEquals("invalid_request", e.error().code());
    }
}
