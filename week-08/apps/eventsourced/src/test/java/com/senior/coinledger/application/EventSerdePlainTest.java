package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletEvent;

/** Plain tests of serialisation, the upcast chain 1 to 2 and the strict reading rules. */
class EventSerdePlainTest {

    private final EventSerde serde = new EventSerde();

    private static StoredEvent stored(String type, int schema, String payload) {
        return new StoredEvent(1, "EV-000001", "M1", 1, schema, type, payload, "c-1", "2026-01-01T00:00:05Z");
    }

    private void assertRefused(String type, int schema, String payload) {
        assertThrows(UnknownEventException.class, () -> serde.toDomain(stored(type, schema, payload)),
                "payload should be refused: " + payload);
    }

    @Test
    void currentSchemaIsTwo() {
        assertEquals(2, EventSerde.CURRENT_SCHEMA);
    }

    @Test
    void toNewWritesTheCurrentSchemaWithFixedFieldOrder() {
        NewEvent event = serde.toNew(new PointsEarned(100, "BONUS"), "c-0001");
        assertEquals("PointsEarned", event.type());
        assertEquals(2, event.schemaVersion());
        assertEquals("{\"points\":100,\"reason\":\"BONUS\"}", event.payload());
        assertEquals("c-0001", event.commandId());
    }

    @Test
    void toNewWritesARedeemWithPointsNotAmount() {
        NewEvent event = serde.toNew(new PointsRedeemed(30, "UNSPECIFIED"), "c-0002");
        assertEquals("PointsRedeemed", event.type());
        assertEquals(2, event.schemaVersion());
        assertEquals("{\"points\":30,\"reason\":\"UNSPECIFIED\"}", event.payload());
    }

    @Test
    void toNewEscapesTextInTheReason() {
        NewEvent event = serde.toNew(new PointsEarned(5, "a\"b"), "c-3");
        assertEquals("{\"points\":5,\"reason\":\"a\\\"b\"}", event.payload());
    }

    @Test
    void typeNameOfEachEvent() {
        assertEquals("PointsEarned", EventSerde.typeName(new PointsEarned(1, "X")));
        assertEquals("PointsRedeemed", EventSerde.typeName(new PointsRedeemed(1, "X")));
    }

    @Test
    void legacyEarnedUsesTheFieldPointsInSchemaOne() {
        NewEvent event = serde.legacy("PointsEarned", 50, "legacy-1");
        assertEquals(1, event.schemaVersion());
        assertEquals("PointsEarned", event.type());
        assertEquals("{\"points\":50}", event.payload());
        assertEquals("legacy-1", event.commandId());
    }

    @Test
    void legacyRedeemedUsesTheFieldAmountInSchemaOne() {
        NewEvent event = serde.legacy("PointsRedeemed", 20, "legacy-2");
        assertEquals(1, event.schemaVersion());
        assertEquals("{\"amount\":20}", event.payload());
    }

    @Test
    void legacyRefusesAnUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> serde.legacy("PointsGifted", 1, "legacy-3"));
    }

    @Test
    void roundTripOfCurrentSchemaKeepsEverything() {
        WalletEvent earned = new PointsEarned(100, "BONUS");
        WalletEvent redeemed = new PointsRedeemed(30, "GIFT CARD");
        NewEvent e1 = serde.toNew(earned, "c-1");
        NewEvent e2 = serde.toNew(redeemed, "c-2");
        assertEquals(earned, serde.toDomain(stored(e1.type(), e1.schemaVersion(), e1.payload())));
        assertEquals(redeemed, serde.toDomain(stored(e2.type(), e2.schemaVersion(), e2.payload())));
    }

    @Test
    void upcastV1EarnedGetsTheReasonLegacy() {
        WalletEvent event = serde.toDomain(stored("PointsEarned", 1, "{\"points\":50}"));
        assertEquals(new PointsEarned(50, "LEGACY"), event);
    }

    @Test
    void upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy() {
        WalletEvent event = serde.toDomain(stored("PointsRedeemed", 1, "{\"amount\":20}"));
        assertEquals(new PointsRedeemed(20, "LEGACY"), event);
    }

    @Test
    void legacyEventsBuiltByTheSerdeAreReadBackByTheUpcastChain() {
        NewEvent earned = serde.legacy("PointsEarned", 70, "legacy-4");
        NewEvent redeemed = serde.legacy("PointsRedeemed", 10, "legacy-5");
        assertEquals(new PointsEarned(70, "LEGACY"), serde.toDomain(stored(earned.type(), 1, earned.payload())));
        assertEquals(new PointsRedeemed(10, "LEGACY"), serde.toDomain(stored(redeemed.type(), 1, redeemed.payload())));
    }

    @Test
    void readingDoesNotChangeTheStoredEvent() {
        StoredEvent legacy = stored("PointsRedeemed", 1, "{\"amount\":20}");
        serde.toDomain(legacy);
        assertEquals(1, legacy.schemaVersion());
        assertEquals("{\"amount\":20}", legacy.payload());
    }

    @Test
    void anUnknownTypeIsRefused() {
        assertRefused("PointsGifted", 2, "{\"points\":1,\"reason\":\"X\"}");
        assertRefused("pointsearned", 2, "{\"points\":1,\"reason\":\"X\"}");
        assertRefused(null, 2, "{\"points\":1,\"reason\":\"X\"}");
    }

    @Test
    void aSchemaVersionAboveTheCurrentOneIsRefused() {
        assertRefused("PointsEarned", 3, "{\"points\":1,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 99, "{\"points\":1,\"reason\":\"X\"}");
    }

    @Test
    void aSchemaVersionBelowOneIsRefused() {
        assertRefused("PointsEarned", 0, "{\"points\":1}");
        assertRefused("PointsEarned", -1, "{\"points\":1}");
    }

    @Test
    void aV1PayloadInTheWrongShapeIsRefused() {
        assertRefused("PointsRedeemed", 1, "{\"points\":20}");
        assertRefused("PointsEarned", 1, "{\"amount\":20}");
        assertRefused("PointsEarned", 1, "{\"points\":20,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 1, "{}");
    }

    @Test
    void aV2PayloadWithAMissingOrUnknownFieldIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1}");
        assertRefused("PointsEarned", 2, "{\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"X\",\"extra\":true}");
        assertRefused("PointsRedeemed", 2, "{\"amount\":1,\"reason\":\"X\"}");
    }

    @Test
    void aDuplicatePropertyIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1,\"points\":2,\"reason\":\"X\"}");
    }

    @Test
    void trailingTokensAreRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"X\"}{}");
    }

    @Test
    void aPointsValueThatIsNotAnIntegralNumberIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":\"100\",\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1.5,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":null,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":true,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":99999999999999999999,\"reason\":\"X\"}");
    }

    @Test
    void aReasonThatIsNotAValidStringIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":5}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":null}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"bad;reason\"}");
    }

    @Test
    void pointsOutsideTheContractRangeAreRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":0,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1000001,\"reason\":\"X\"}");
        assertRefused("PointsRedeemed", 1, "{\"amount\":-5}");
    }

    @Test
    void boundaryPointsAreAccepted() {
        assertEquals(new PointsEarned(1, "X"), serde.toDomain(stored("PointsEarned", 2, "{\"points\":1,\"reason\":\"X\"}")));
        assertEquals(new PointsEarned(1_000_000, "X"),
                serde.toDomain(stored("PointsEarned", 2, "{\"points\":1000000,\"reason\":\"X\"}")));
    }

    @Test
    void aPayloadThatIsNotAJsonObjectIsRefused() {
        assertRefused("PointsEarned", 2, "");
        assertRefused("PointsEarned", 2, "not json");
        assertRefused("PointsEarned", 2, "[1,2]");
        assertRefused("PointsEarned", 2, "42");
        assertRefused("PointsEarned", 2, null);
    }
}
