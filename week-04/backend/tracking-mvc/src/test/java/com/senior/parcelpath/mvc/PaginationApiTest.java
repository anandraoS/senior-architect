package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Keyset pagination (ADR-006): the 45-event history of PP-000050 in pages of 20, 20 and 5, the list of 100 parcels in five
 * pages, and the stability of the cursors when a courier event is appended between two page requests. Shared application
 * context.
 */
@Timeout(120)
class PaginationApiTest extends AbstractMvcTest {

    /** One fetched page: the parsed body plus the values the tests look at. */
    private record Page(JsonNode body, List<Integer> seqs, String nextCursor, int limit) {
    }

    private Page historyPage(String parcelId, int limit, String cursor) {
        String path = historyPath(parcelId) + "?limit=" + limit + (cursor == null ? "" : "&cursor=" + cursor);
        Response response = http.get(path);
        assertEquals(200, response.status(), path + " -> " + response.body());
        JsonNode body = Json.tree(response.body());
        List<Integer> seqs = new ArrayList<>();
        JsonNode items = body.path("items");
        for (int i = 0; i < items.size(); i++) {
            seqs.add(Json.num(items.get(i), "seq"));
        }
        return new Page(body, seqs, Json.str(body, "nextCursor"), Json.num(body, "limit"));
    }

    private static List<Integer> range(int from, int toInclusive) {
        List<Integer> values = new ArrayList<>();
        for (int i = from; i <= toInclusive; i++) {
            values.add(i);
        }
        return values;
    }

    @Test
    void theHistoryOfParcel50WalksThreePagesOfTwentyTwentyAndFive() {
        // Proves: brief 4: 45 events, limit=20 gives pages of 20, 20 and 5 with seq 1..45 in order, nextCursor null at the end.
        Page first = historyPage("PP-000050", 20, null);
        assertEquals(range(1, 20), first.seqs());
        assertNotNull(first.nextCursor(), "page 1 has a cursor");
        assertEquals(20, first.limit());

        Page second = historyPage("PP-000050", 20, first.nextCursor());
        assertEquals(range(21, 40), second.seqs());
        assertNotNull(second.nextCursor(), "page 2 has a cursor");

        Page third = historyPage("PP-000050", 20, second.nextCursor());
        assertEquals(range(41, 45), third.seqs());
        assertNull(third.nextCursor(), "the last page has no cursor");
        assertEquals(20, third.limit(), "the limit field echoes the effective limit, not the page size");
    }

    @Test
    void theListWalksFivePagesOfTwentyInAscendingIdOrder() {
        // Proves: the list cursor (by id) walks 100 parcels in 5 pages of 20 without gaps or duplicates.
        List<String> ids = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        do {
            String path = "/api/v1/parcels?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            Response response = http.get(path);
            assertEquals(200, response.status(), path + " -> " + response.body());
            JsonNode body = Json.tree(response.body());
            JsonNode items = body.path("items");
            assertEquals(20, items.size(), "page " + (pages + 1));
            for (int i = 0; i < items.size(); i++) {
                ids.add(Json.str(items.get(i), "parcelId"));
            }
            cursor = Json.str(body, "nextCursor");
            pages++;
            assertTrue(pages <= 5, "more than five pages: " + ids.size() + " ids so far");
        } while (cursor != null);
        assertEquals(5, pages);
        assertEquals(100, ids.size());
        for (int i = 0; i < 100; i++) {
            assertEquals(String.format("PP-%06d", i + 1), ids.get(i), "position " + i);
        }
    }

    @Test
    void aCourierEventAppendedBetweenPagesChangesNeitherEarlierItemsNorCreatesDuplicates() {
        // Proves: S04-03: a keyset cursor is stable for appends: page 1 re-read is identical, page 2 starts at seq 21 and
        // page 3 ends with the new event (seq 46); every seq appears once.
        Page first = historyPage("PP-000050", 20, null);
        assertEquals(range(1, 20), first.seqs());

        Response appended = postEvent("PP-000050", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "between pages"));
        assertEquals(201, appended.status(), appended.body());

        Page second = historyPage("PP-000050", 20, first.nextCursor());
        assertEquals(range(21, 40), second.seqs());
        Page third = historyPage("PP-000050", 20, second.nextCursor());
        assertEquals(range(41, 46), third.seqs(), "the five old events and the new one");
        assertNull(third.nextCursor());

        List<Integer> all = new ArrayList<>(first.seqs());
        all.addAll(second.seqs());
        all.addAll(third.seqs());
        assertEquals(range(1, 46), all, "no gap and no duplicate across the three pages");

        Page firstAgain = historyPage("PP-000050", 20, null);
        assertEquals(first.body().path("items"), firstAgain.body().path("items"), "the earlier page did not change");
        assertEquals(first.nextCursor(), firstAgain.nextCursor(), "the cursor of page 1 did not change");
    }

    @Test
    void aLastPageThatIsExactlyFullHasNoCursor() {
        // Proves: nextCursor is null on the last page even when that page is full (no empty trailing page): 45 events at
        // limit 45, and the 3 events of PP-000100 one by one.
        Page whole = historyPage("PP-000050", 45, null);
        assertEquals(range(1, 45), whole.seqs());
        assertNull(whole.nextCursor(), "limit 45 returns everything: no cursor");

        Page one = historyPage("PP-000100", 1, null);
        assertEquals(List.of(1), one.seqs());
        assertNotNull(one.nextCursor());
        Page two = historyPage("PP-000100", 1, one.nextCursor());
        assertEquals(List.of(2), two.seqs());
        assertNotNull(two.nextCursor());
        Page three = historyPage("PP-000100", 1, two.nextCursor());
        assertEquals(List.of(3), three.seqs());
        assertNull(three.nextCursor(), "the third and last event ends the walk");
    }

    @Test
    void theEffectiveLimitIsEchoedForHistoryAndList() {
        // Proves: HistoryPage.limit and ParcelPage.limit echo the effective limit: the default 20 or the requested one.
        assertEquals(20, historyPage("PP-000050", 20, null).limit());
        assertEquals(7, historyPage("PP-000050", 7, null).limit());
        assertEquals(20, Json.num(Json.tree(http.get("/api/v1/parcels").body()), "limit"));
        assertEquals(7, Json.num(Json.tree(http.get("/api/v1/parcels?limit=7").body()), "limit"));
        assertEquals(20, Json.num(Json.tree(http.get(historyPath("PP-000050")).body()), "limit"));
    }
}
