package com.senior.ordertown.baseline.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.config.ApiException;
import com.senior.ordertown.baseline.model.InventoryRecord;

/**
 * Plain test (no Spring context) of {@link InventoryRepository}: the one class of the baseline that can be tested alone,
 * because it has no collaborator. (Its parameter type is still the ORDER area's {@code OrderLineRecord}, which is itself
 * a BASELINE FLAW.)
 */
class InventoryRepositoryPlainTest {

    private final InventoryRepository repository = new InventoryRepository();

    @Test
    void reserveAllIsAllOrNothingAndTheFirstBadLineDecides() {
        ApiException insufficient = assertThrows(ApiException.class,
                () -> repository.reserveAll(TangleFixture.lines("P1", 2, "P2", 2)));
        assertEquals(422, insufficient.status());
        assertEquals("insufficient_stock", insufficient.code());
        assertEquals(0, repository.find("P1").getReserved());

        ApiException unknown = assertThrows(ApiException.class,
                () -> repository.reserveAll(TangleFixture.lines("P1", 1, "P9", 1)));
        assertEquals("product_not_found", unknown.code());
        assertEquals(0, repository.find("P1").getReserved());

        repository.reserveAll(TangleFixture.lines("P1", 5));
        assertEquals(5, repository.find("P1").getReserved());
        assertEquals(0, repository.find("P1").available());
    }

    @Test
    void releaseUndoesAReservationAndCommitConsumesIt() {
        repository.reserveAll(TangleFixture.lines("P1", 3, "P2", 1));

        repository.release(TangleFixture.lines("P1", 3));
        assertEquals(0, repository.find("P1").getReserved());
        assertEquals(5, repository.find("P1").getOnHand());

        repository.commit(TangleFixture.lines("P2", 1));
        assertEquals(0, repository.find("P2").getOnHand());
        assertEquals(0, repository.find("P2").getReserved());
    }

    @Test
    void theRepositoryHandsOutTheLiveRecordAndResetRestoresTheFixture() {
        // BASELINE FLAW pinned: a caller changes the stock without the repository noticing
        InventoryRecord live = repository.find("P1");
        assertSame(live, repository.findAll().get(0));
        live.setReserved(99);
        assertEquals(99, repository.find("P1").getReserved());

        repository.reset();

        assertEquals(5, repository.find("P1").getOnHand());
        assertEquals(0, repository.find("P1").getReserved());
        assertEquals(1, repository.find("P2").getOnHand());
    }
}
