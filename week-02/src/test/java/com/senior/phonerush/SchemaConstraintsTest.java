package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.support.AbstractPhoneRushTest;

/**
 * The database itself must refuse impossible states, whatever the application code does. Everything here goes straight
 * through the repositories or {@code JdbcClient} against the real PostgreSQL (schema {@code phonerush_test}); these tests
 * share that schema with every other test class and must not run in parallel.
 */
class SchemaConstraintsTest extends AbstractPhoneRushTest {

    private Reservation reservation(String key, String shopperId, ReservationStatus status) {
        Instant now = clock.instant();
        return new Reservation(UUID.randomUUID(), key, shopperId, SKU, 1, status, null, now, now.plusSeconds(120), now);
    }

    private static boolean isPlainConstraintViolation(RuntimeException e) {
        return e instanceof DataIntegrityViolationException && !(e instanceof DuplicateKeyException);
    }

    @Test
    void negativeStockIsRejectedByTheCheckConstraint() {
        RuntimeException available = assertThrows(RuntimeException.class,
                () -> jdbc.sql("UPDATE inventory SET available = -1 WHERE sku = :sku").param("sku", SKU).update());
        assertTrue(isPlainConstraintViolation(available), String.valueOf(available));
        RuntimeException total = assertThrows(RuntimeException.class,
                () -> jdbc.sql("UPDATE inventory SET total = -1, available = 0 WHERE sku = :sku").param("sku", SKU).update());
        assertTrue(isPlainConstraintViolation(total), String.valueOf(total));
        assertTrue(stock().reconciled());
        assertEquals(3, stock().available());
    }

    @Test
    void availableAboveTotalIsRejected() {
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> jdbc.sql("UPDATE inventory SET available = total + 1 WHERE sku = :sku").param("sku", SKU).update());
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        assertEquals(3, stock().available());
    }

    @Test
    void cartQuantityZeroIsRejected() {
        RuntimeException e = assertThrows(RuntimeException.class, () -> carts.upsert("S001", SKU, 0, clock.instant()));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        assertTrue(carts.lines("S001").isEmpty());
    }

    @Test
    void cartQuantityThreeIsRejectedButOneAndTwoAreAccepted() {
        RuntimeException e = assertThrows(RuntimeException.class, () -> carts.upsert("S001", SKU, 3, clock.instant()));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        carts.upsert("S001", SKU, 1, clock.instant());
        assertEquals(1, carts.lines("S001").get(0).qty());
        carts.upsert("S001", SKU, 2, clock.instant());
        assertEquals(2, carts.lines("S001").get(0).qty());
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedAsDuplicateKey() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.RESERVED));
        assertThrows(DuplicateKeyException.class,
                () -> reservationRepo.insert(reservation("schema-key-0001", "S002", ReservationStatus.RESERVED)));
        assertEquals(1, reservationRepo.count());
    }

    @Test
    void secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.RESERVED));
        assertThrows(DuplicateKeyException.class,
                () -> reservationRepo.insert(reservation("schema-key-0002", "S001", ReservationStatus.RESERVED)));
        assertEquals(1, reservationRepo.count());
    }

    @Test
    void aConfirmedReservationAlsoBlocksANewActiveOne() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.CONFIRMED));
        assertThrows(DuplicateKeyException.class,
                () -> reservationRepo.insert(reservation("schema-key-0002", "S001", ReservationStatus.RESERVED)));
        reservationRepo.insert(reservation("schema-key-0003", "S002", ReservationStatus.RESERVED));
        assertEquals(2, reservationRepo.count());
    }

    @Test
    void anExpiredReservationDoesNotBlockANewReservedOne() {
        reservationRepo.insert(reservation("schema-key-0001", "S001", ReservationStatus.EXPIRED));
        reservationRepo.insert(reservation("schema-key-0002", "S001", ReservationStatus.EXPIRED));
        reservationRepo.insert(reservation("schema-key-0003", "S001", ReservationStatus.RESERVED));
        assertEquals(3, reservationRepo.count());
    }

    @Test
    void reservationForAnUnknownSkuIsRejectedByTheForeignKey() {
        Instant now = clock.instant();
        Reservation orphan = new Reservation(UUID.randomUUID(), "schema-key-0001", "S001", "NO-SUCH-SKU", 1,
                ReservationStatus.RESERVED, null, now, now.plusSeconds(120), now);
        RuntimeException e = assertThrows(RuntimeException.class, () -> reservationRepo.insert(orphan));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        RuntimeException cart = assertThrows(RuntimeException.class,
                () -> carts.upsert("S001", "NO-SUCH-SKU", 1, clock.instant()));
        assertTrue(isPlainConstraintViolation(cart), String.valueOf(cart));
        assertEquals(0, reservationRepo.count());
    }

    @Test
    void stockEventReasonMustBeOneOfTheFourKnownValues() {
        Instant now = clock.instant();
        long before = eventsRepo.count();
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> eventsRepo.append(SKU, -1, "BOGUS", null, now));
        assertTrue(isPlainConstraintViolation(e), String.valueOf(e));
        for (String reason : new String[] {"RESERVE", "EXPIRE", "RESET", "UNSAFE_RESERVE"}) {
            eventsRepo.append(SKU, 0, reason, null, now);
        }
        assertEquals(before + 4, eventsRepo.count());
    }

    @Test
    void reservationStatusQuantityAndProductPriceAreChecked() {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        String insert = "INSERT INTO reservations (id, idempotency_key, shopper_id, sku, qty, status, created_at, expires_at,"
                + " updated_at) VALUES (:id, :key, 'S001', :sku, :qty, :status, :now, :now, :now)";
        RuntimeException badStatus = assertThrows(RuntimeException.class, () -> jdbc.sql(insert)
                .param("id", UUID.randomUUID()).param("key", "schema-key-0001").param("sku", SKU)
                .param("qty", Integer.valueOf(1)).param("status", "BOGUS").param("now", now).update());
        assertTrue(isPlainConstraintViolation(badStatus), String.valueOf(badStatus));
        RuntimeException badQty = assertThrows(RuntimeException.class, () -> jdbc.sql(insert)
                .param("id", UUID.randomUUID()).param("key", "schema-key-0002").param("sku", SKU)
                .param("qty", Integer.valueOf(0)).param("status", "RESERVED").param("now", now).update());
        assertTrue(isPlainConstraintViolation(badQty), String.valueOf(badQty));
        RuntimeException badPrice = assertThrows(RuntimeException.class, () -> jdbc.sql(
                        "INSERT INTO products (sku, name, price_minor, currency) VALUES ('SCHEMA-TEST', 'x', 0, 'INR')")
                .update());
        assertTrue(isPlainConstraintViolation(badPrice), String.valueOf(badPrice));
        assertFalse(reservationRepo.count() > 0);
    }
}
