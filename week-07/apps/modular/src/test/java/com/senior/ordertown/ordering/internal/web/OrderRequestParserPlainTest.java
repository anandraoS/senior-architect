package com.senior.ordertown.ordering.internal.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.StockLine;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Plain unit test (no Spring context) of the strict order request reading: media type, body limit, UTF-8, JSON shape.
 */
class OrderRequestParserPlainTest {

    private static void assertInvalidRequest(String body) {
        DomainException e = assertThrows(DomainException.class, () -> OrderRequestParser.parse(body), body);
        assertEquals("invalid_request", e.code(), body);
        assertEquals(ErrorKind.INVALID, e.kind(), body);
    }

    @Test
    void acceptsAStandardOrder() {
        PlaceOrderCommand command = OrderRequestParser.parse(
                "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2}]}");
        assertEquals("C-100", command.customerId());
        assertEquals(List.of(new StockLine("P1", 2)), command.lines());
    }

    @Test
    void emptyAndTooManyLinesPassTheShapeCheckBecauseTheServiceJudgesThem() {
        assertEquals(0, OrderRequestParser.parse("{\"customerId\":\"C-1\",\"lines\":[]}").lines().size());
        StringBuilder many = new StringBuilder("{\"customerId\":\"C-1\",\"lines\":[");
        for (int i = 1; i <= 7; i++) {
            many.append(i > 1 ? "," : "").append("{\"productId\":\"P").append(i).append("\",\"quantity\":1}");
        }
        many.append("]}");
        assertEquals(7, OrderRequestParser.parse(many.toString()).lines().size());
    }

    @Test
    void quantityValuesOutsideTheBusinessRangeStillPassTheShapeCheck() {
        PlaceOrderCommand command = OrderRequestParser.parse(
                "{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\",\"quantity\":0},{\"productId\":\"P2\",\"quantity\":500}]}");
        assertEquals(0, command.lines().get(0).quantity());
        assertEquals(500, command.lines().get(1).quantity());
    }

    @Test
    void emptyBlankAndMalformedBodiesAreInvalidRequest() {
        assertInvalidRequest("");
        assertInvalidRequest("   ");
        assertInvalidRequest("{");
        assertInvalidRequest("[]");
        assertInvalidRequest("null");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[]} trailing");
    }

    @Test
    void missingWrongTypeAndNullFieldsAreInvalidRequest() {
        assertInvalidRequest("{\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":\"C-1\"}");
        assertInvalidRequest("{\"customerId\":5,\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":null,\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":null}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":{}}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[1]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"quantity\":1}]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\"}]}");
    }

    @Test
    void quantityMustBeAnIntegralNumberThatFitsAnInt() {
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\",\"quantity\":\"2\"}]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2.5}]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\",\"quantity\":2147483648}]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\",\"quantity\":null}]}");
    }

    @Test
    void unknownAndDuplicatePropertiesAreInvalidRequest() {
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[],\"note\":\"x\"}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P1\",\"quantity\":1,\"price\":1}]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"customerId\":\"C-2\",\"lines\":[]}");
    }

    @Test
    void idsMustMatchThePattern() {
        assertInvalidRequest("{\"customerId\":\"\",\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":\"C 1\",\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":\"C-1\\n\",\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":\"" + "A".repeat(33) + "\",\"lines\":[]}");
        assertInvalidRequest("{\"customerId\":\"C-1\",\"lines\":[{\"productId\":\"P_1\",\"quantity\":1}]}");
        assertEquals("A".repeat(32), OrderRequestParser.parse(
                "{\"customerId\":\"" + "A".repeat(32) + "\",\"lines\":[]}").customerId());
    }

    @Test
    void bodyReadingEnforcesTheSizeLimitAndStrictUtf8() throws IOException {
        byte[] ok = new byte[ApiJson.MAX_BODY_BYTES];
        assertEquals(ok.length, OrderRequestParser.readBody(new ByteArrayInputStream(ok)).length);
        byte[] tooBig = new byte[ApiJson.MAX_BODY_BYTES + 1];
        DomainException large = assertThrows(DomainException.class,
                () -> OrderRequestParser.readBody(new ByteArrayInputStream(tooBig)));
        assertEquals("invalid_request", large.code());

        byte[] valid = "{\"customerId\":\"C-1\",\"lines\":[]}".getBytes(StandardCharsets.UTF_8);
        assertEquals("C-1", OrderRequestParser.parse(valid).customerId());
        // 0xC3 0x28 is an invalid UTF-8 sequence inside a JSON string
        byte[] malformed = "{\"customerId\":\"C-1\",\"lines\":[]}".getBytes(StandardCharsets.UTF_8);
        malformed[15] = (byte) 0xC3;
        malformed[16] = (byte) 0x28;
        DomainException bad = assertThrows(DomainException.class, () -> OrderRequestParser.parse(malformed));
        assertEquals("invalid_request", bad.code());
        assertThrows(DomainException.class, () -> OrderRequestParser.parse(new byte[0]));
    }
}
