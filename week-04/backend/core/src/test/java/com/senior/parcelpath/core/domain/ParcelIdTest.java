package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the tracking number format. */
class ParcelIdTest {

    @Test
    void acceptsWellFormedIds() {
        assertTrue(ParcelId.isValid("PP-000001"));
        assertTrue(ParcelId.isValid("PP-000050"));
        assertTrue(ParcelId.isValid("PP-999999"));
    }

    @Test
    void rejectsMalformedIds() {
        String[] bad = {null, "", " ", "PP-12", "pp-000001", "PP-0000011", "PP-00000A", "PP000001", "XX-000001",
                "PP-000001 ", " PP-000001", "PP-000001\n", "PP--00001", "PP-+00001", "PP-00001١"};
        for (String id : bad) {
            assertFalse(ParcelId.isValid(id), "must be invalid: " + id);
        }
    }

    @Test
    void formatsIndexesWithSixDigits() {
        assertEquals("PP-000001", ParcelId.format(1));
        assertEquals("PP-000050", ParcelId.format(50));
        assertEquals("PP-000100", ParcelId.format(100));
        assertEquals("PP-999999", ParcelId.format(999_999));
    }

    @Test
    void formatRejectsOutOfRangeIndexes() {
        assertThrows(IllegalArgumentException.class, () -> ParcelId.format(0));
        assertThrows(IllegalArgumentException.class, () -> ParcelId.format(-1));
        assertThrows(IllegalArgumentException.class, () -> ParcelId.format(1_000_000));
    }

    @Test
    void indexIsTheInverseOfFormat() {
        for (int i : new int[] {1, 7, 50, 100, 4321, 999_999}) {
            assertEquals(i, ParcelId.index(ParcelId.format(i)));
        }
    }

    @Test
    void indexOfAMalformedIdIsInvalidParcelId() {
        ParcelPathException e = assertThrows(ParcelPathException.class, () -> ParcelId.index("PP-12"));
        assertEquals(400, e.httpStatus());
        assertEquals("invalid_parcel_id", e.code());
        assertThrows(ParcelPathException.class, () -> ParcelId.index(null));
    }
}
