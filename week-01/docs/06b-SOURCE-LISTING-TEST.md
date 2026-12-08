# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-01` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `src/test/java/com/senior/booknest/BookNestApiTest.java` | 239 | `1714970cff7f5c66d7eb58031316e9334cdabc2aec3cf1001f63c886d5b00041` |
| 2 | `src/test/java/com/senior/booknest/SecureDefaultsApiTest.java` | 102 | `12c3d33dde85601f1f24e01e4c86717164b54963b6f1cb7e1957e09b07c4a7ab` |
| 3 | `src/test/java/com/senior/booknest/cache/RecommendationCacheTest.java` | 154 | `8ef79b38599142cc4b716906b84c8de5940a36d574b1f8a30d99deee556e021a` |
| 4 | `src/test/java/com/senior/booknest/catalog/CsvImporterTest.java` | 204 | `2c829e5c5e2ba586eba05c8dcf92bc4dc63cff36ad558a822a7ae6f1b7fef197` |
| 5 | `src/test/java/com/senior/booknest/catalog/SyntheticDataTest.java` | 89 | `831c661f34ee450d2b090ad646e12ce726383c2b240c385d1cff24e4b7e76eb6` |
| 6 | `src/test/java/com/senior/booknest/recommend/RecommendationServiceTest.java` | 124 | `f941530a128520c481be01edfe608d0bbd4aa137a83942de31ec9ddc0e16c69a` |
| 7 | `src/test/java/com/senior/booknest/search/SearchEquivalenceTest.java` | 143 | `74124757243f159d069e0d4a3a0c9b68a74c2471ee2ce461e03bbf21c6b3df7f` |

## `src/test/java/com/senior/booknest/BookNestApiTest.java`

`````java
package com.senior.booknest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * End-to-end HTTP tests against a real server on a random loopback port. The token below is an obviously fake test
 * literal, not a secret. Bodies are checked by substring so that no JSON library is needed.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "booknest.admin.token=test-token-not-a-secret",
            "booknest.lab.enabled=true",
            "booknest.seed.books=2000"
        })
class BookNestApiTest {

    private static final String TOKEN = "test-token-not-a-secret";
    private static final String HEADER = "sku,title,author,genre,year,priceMinor,ratingTenths";
    private static final Pattern TOTAL = Pattern.compile("\"total\":(\\d+)");

    @Value("${local.server.port}")
    private int port;

    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    private record Response(int status, String body) {
    }

    private Response get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private Response post(String path, String token, String contentType, String body)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        if (token != null) {
            builder.header("X-Admin-Token", token);
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private static int totalOf(String body) {
        Matcher matcher = TOTAL.matcher(body);
        assertTrue(matcher.find(), "no total in: " + body);
        return Integer.parseInt(matcher.group(1));
    }

    @Test
    void searchUsesTheIndexedEngineByDefault() throws Exception {
        Response response = get("/books?q=garden");
        assertEquals(200, response.status());
        assertTrue(response.body().contains("\"engine\":\"indexed\""), response.body());
        assertTrue(totalOf(response.body()) > 0);
    }

    @Test
    void linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine() throws Exception {
        Response indexed = get("/books?q=the+garden&limit=50");
        Response linear = get("/books?q=the+garden&limit=50&engine=linear");
        assertEquals(200, indexed.status());
        assertEquals(200, linear.status());
        assertTrue(linear.body().contains("\"engine\":\"linear\""), linear.body());
        assertEquals(totalOf(indexed.body()), totalOf(linear.body()));
        assertEquals(indexed.body().replace("\"engine\":\"indexed\"", "\"engine\":\"linear\""), linear.body());
        assertEquals(400, get("/books?q=garden&engine=bogus").status());
    }

    @Test
    void numericParametersAreValidated() throws Exception {
        for (String path : List.of(
                "/books?limit=0", "/books?limit=101", "/books?offset=-1", "/books?offset=10001", "/books?limit=abc")) {
            assertEquals(400, get(path).status(), path);
        }
        Response limit = get("/books?limit=0");
        assertTrue(limit.body().contains("\"error\":\"invalid_parameter\""), limit.body());
    }

    @Test
    void genreAndQueryLengthAreValidated() throws Exception {
        assertEquals(400, get("/books?genre=poetry").status());
        assertEquals(200, get("/books?genre=fiction&limit=5").status());
        assertEquals(400, get("/books?q=" + "a".repeat(101)).status());
        assertEquals(200, get("/books?q=" + "a".repeat(100)).status());
    }

    @Test
    void bookLookupByIdFindsAndMisses() throws Exception {
        Response found = get("/books/1");
        assertEquals(200, found.status());
        assertTrue(found.body().contains("\"sku\":\"BN-000001\""), found.body());
        Response missing = get("/books/999999999");
        assertEquals(404, missing.status());
        assertTrue(missing.body().contains("\"error\":\"book_not_found\""), missing.body());
        assertEquals(400, get("/books/abc").status());
    }

    @Test
    void recommendationsAreCachedAndValidated() throws Exception {
        Response first = get("/recommendations?customerId=1&session=api-rec-1");
        Response second = get("/recommendations?customerId=1&session=api-rec-1");
        assertEquals(200, first.status());
        assertTrue(first.body().contains("\"cacheHit\":false"), first.body());
        assertEquals(200, second.status());
        assertTrue(second.body().contains("\"cacheHit\":true"), second.body());

        Response unknown = get("/recommendations?customerId=99999");
        assertEquals(404, unknown.status());
        assertTrue(unknown.body().contains("\"error\":\"customer_not_found\""), unknown.body());
        assertEquals(400, get("/recommendations?customerId=1&session=bad%20session").status());
        assertEquals(400, get("/recommendations?customerId=1&limit=51").status());
        assertEquals(400, get("/recommendations").status());
    }

    @Test
    void cacheStatisticsShowTheBoundedCache() throws Exception {
        Response response = get("/cache/stats");
        assertEquals(200, response.status());
        assertTrue(response.body().contains("\"mode\":\"bounded\""), response.body());
        assertTrue(response.body().contains("\"maxEntries\":500"), response.body());
    }

    @Test
    void adminEndpointsRequireTheToken() throws Exception {
        String csv = HEADER + "\nAUTH-1,Auth Book,Ann Author,FICTION,2000,1000,30\n";
        assertEquals(401, post("/admin/import", null, "text/csv", csv).status());
        assertEquals(401, post("/admin/import", "wrong-token", "text/csv", csv).status());
        assertEquals(401, post("/admin/cache/clear", null, "text/plain", "").status());
        assertEquals(401, post("/admin/cache/clear", "wrong-token", "text/plain", "").status());
    }

    @Test
    void importAddsBooksAndReimportIsHarmless() throws Exception {
        String csv = HEADER + "\nAPI-1,Apitest Imported Volume,Test Author,MYSTERY,2020,1500,40\n";
        Response first = post("/admin/import", TOKEN, "text/csv; charset=utf-8", csv);
        assertEquals(200, first.status(), first.body());
        assertTrue(first.body().contains("\"accepted\":1"), first.body());
        Response again = post("/admin/import", TOKEN, "text/csv", csv);
        assertEquals(200, again.status());
        assertTrue(again.body().contains("\"accepted\":0"), again.body());
        assertTrue(again.body().contains("\"rejected\":1"), again.body());
        Response search = get("/books?q=apitest+imported");
        assertEquals(200, search.status());
        assertTrue(search.body().contains("\"sku\":\"API-1\""), search.body());
    }

    @Test
    void importRefusesBadMediaTypesAndBadHeaders() throws Exception {
        String csv = HEADER + "\nMT-1,Media Book,Ann Author,FICTION,2000,1000,30\n";
        assertEquals(415, post("/admin/import", TOKEN, "application/json", csv).status());
        assertEquals(415, post("/admin/import", TOKEN, "text/csvx", csv).status());
        Response badHeader = post("/admin/import", TOKEN, "text/csv", "sku,title\nA,B\n");
        assertEquals(400, badHeader.status());
        assertTrue(badHeader.body().contains("\"error\":\"invalid_csv\""), badHeader.body());
    }

    @Test
    void importRefusesABodyOverFiveMebibytes() throws Exception {
        String body = "a".repeat(5 * 1024 * 1024 + 1);
        Response response = post("/admin/import", TOKEN, "text/csv", body);
        assertEquals(413, response.status());
        assertTrue(response.body().contains("\"error\":\"payload_too_large\""), response.body());
    }

    @Test
    void cacheClearEmptiesTheCache() throws Exception {
        assertEquals(200, get("/recommendations?customerId=2&session=api-clear-1").status());
        Response cleared = post("/admin/cache/clear", TOKEN, "text/plain", "");
        assertEquals(200, cleared.status());
        assertTrue(cleared.body().contains("\"status\":\"cleared\""), cleared.body());
        Response stats = get("/cache/stats");
        assertTrue(stats.body().contains("\"size\":0"), stats.body());
    }

    @Test
    void labEndpointsWorkAndEnforceTheirCaps() throws Exception {
        Response allocate = get("/lab/allocate?kb=64&count=10");
        assertEquals(200, allocate.status());
        assertTrue(allocate.body().contains("\"allocatedKiB\":640"), allocate.body());
        Response cpu = get("/lab/cpu?n=20");
        assertEquals(200, cpu.status());
        assertTrue(cpu.body().contains("\"fib\":6765"), cpu.body());
        Response contend = get("/lab/contend?holdMs=1");
        assertEquals(200, contend.status());
        assertTrue(contend.body().contains("\"heldMs\":1"), contend.body());

        assertEquals(400, get("/lab/allocate?kb=1024&count=1000").status());
        assertEquals(400, get("/lab/allocate?kb=0&count=1").status());
        assertEquals(400, get("/lab/cpu?n=41").status());
        assertEquals(400, get("/lab/contend?holdMs=201").status());
    }

    @Test
    void errorBodiesNeverLeakInternals() throws Exception {
        List<Response> responses = List.of(
                get("/no-such-path"),
                get("/books?limit=0"),
                get("/books?limit=abc"),
                get("/books/999999999"),
                get("/recommendations?customerId=99999"),
                post("/books", null, "text/plain", "x"),
                post("/admin/import", null, "text/csv", "x"));
        for (Response response : responses) {
            assertTrue(response.status() >= 400 && response.status() < 500, "status " + response.status());
            assertFalse(response.body().contains("Exception"), response.body());
            assertFalse(response.body().contains("at com."), response.body());
            assertFalse(response.body().contains("java."), response.body());
        }
        assertEquals(404, responses.get(0).status());
        assertEquals(405, responses.get(5).status());
    }
}
`````

## `src/test/java/com/senior/booknest/SecureDefaultsApiTest.java`

`````java
package com.senior.booknest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Proves the secure defaults: with no configuration beyond the packaged defaults, admin endpoints are disabled
 * (503), lab endpoints do not exist (404), the engine override is refused (400), sensitive actuator endpoints are
 * not exposed and the server is bound to the loopback address.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecureDefaultsApiTest {

    private record Response(int status, String body) {
    }

    @Value("${local.server.port}")
    private int port;

    @Value("${server.address}")
    private String serverAddress;

    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    private Response send(String method, String path, String contentType, String token, String body)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(30))
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        if (token != null) {
            builder.header("X-Admin-Token", token);
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private Response get(String path) throws IOException, InterruptedException {
        return send("GET", path, null, null, "");
    }

    @Test
    void adminEndpointsAreDisabledWhenNoTokenIsConfigured() throws Exception {
        Response imported = send("POST", "/admin/import", "text/csv", null, "sku,title\n");
        assertEquals(503, imported.status());
        assertTrue(imported.body().contains("\"error\":\"admin_disabled\""), imported.body());
        assertEquals(503, send("POST", "/admin/cache/clear", "text/plain", null, "").status());
    }

    @Test
    void adminEndpointsStayClosedEvenWhenATokenIsPresented() throws Exception {
        assertEquals(503, send("POST", "/admin/cache/clear", "text/plain", "anything", "").status());
        assertEquals(503, send("POST", "/admin/import", "text/csv", "anything", "sku,title\n").status());
    }

    @Test
    void labEndpointsDoNotExistByDefault() throws Exception {
        assertEquals(404, get("/lab/allocate?kb=1&count=1").status());
        assertEquals(404, get("/lab/cpu?n=5").status());
        assertEquals(404, get("/lab/contend?holdMs=1").status());
    }

    @Test
    void theEngineOverrideIsRefusedWithoutLabMode() throws Exception {
        assertEquals(400, get("/books?q=garden&engine=linear").status());
        assertEquals(400, get("/books?q=garden&engine=indexed").status());
        assertEquals(200, get("/books?q=garden").status());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() throws Exception {
        assertEquals(404, get("/actuator/env").status());
        assertEquals(404, get("/actuator/heapdump").status());
        assertEquals(404, get("/actuator/threaddump").status());
        assertEquals(404, get("/actuator/beans").status());
    }

    @Test
    void healthIsExposedAndReportsUp() throws Exception {
        Response health = get("/actuator/health");
        assertEquals(200, health.status());
        assertTrue(health.body().contains("\"status\":\"UP\""), health.body());
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        assertEquals("127.0.0.1", serverAddress);
    }
}
`````

## `src/test/java/com/senior/booknest/cache/RecommendationCacheTest.java`

`````java
package com.senior.booknest.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class RecommendationCacheTest {

    private static CachedRecommendation entry() {
        return new CachedRecommendation(1L, List.of(), new byte[0]);
    }

    @Test
    void boundedCacheEvictsTheLeastRecentlyUsedEntry() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(3);
        cache.put("a", entry());
        cache.put("b", entry());
        cache.put("c", entry());
        cache.put("d", entry());
        assertEquals(3, cache.stats().size());
        assertTrue(cache.get("a").isEmpty(), "a was the eldest and must be evicted");
        assertTrue(cache.get("b").isPresent());
        assertTrue(cache.get("c").isPresent());
        assertTrue(cache.get("d").isPresent());
        assertEquals(1, cache.stats().evictions());
    }

    @Test
    void aGetRefreshesRecency() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(3);
        cache.put("a", entry());
        cache.put("b", entry());
        cache.put("c", entry());
        assertTrue(cache.get("a").isPresent());
        cache.put("d", entry());
        assertTrue(cache.get("b").isEmpty(), "b became the eldest after a was read");
        assertTrue(cache.get("a").isPresent());
        assertTrue(cache.get("c").isPresent());
        assertTrue(cache.get("d").isPresent());
    }

    @Test
    void statisticsCountHitsMissesAndEvictions() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(2);
        assertTrue(cache.get("x").isEmpty());
        cache.put("x", entry());
        assertTrue(cache.get("x").isPresent());
        cache.put("y", entry());
        cache.put("z", entry());
        CacheStats stats = cache.stats();
        assertEquals("bounded", stats.mode());
        assertEquals(1, stats.hits());
        assertEquals(1, stats.misses());
        assertEquals(1, stats.evictions());
        assertEquals(2, stats.size());
        assertEquals(2, stats.maxEntries());
    }

    @Test
    void clearEmptiesTheCacheAndResetsCounters() {
        BoundedRecommendationCache cache = new BoundedRecommendationCache(2);
        cache.put("a", entry());
        cache.put("b", entry());
        cache.put("c", entry());
        cache.get("c");
        cache.get("missing");
        cache.clear();
        CacheStats stats = cache.stats();
        assertEquals(0, stats.size());
        assertEquals(0, stats.hits());
        assertEquals(0, stats.misses());
        assertEquals(0, stats.evictions());
    }

    @Test
    void constructorRejectsANonPositiveBound() {
        assertThrows(IllegalArgumentException.class, () -> new BoundedRecommendationCache(0));
        assertThrows(IllegalArgumentException.class, () -> new BoundedRecommendationCache(-1));
    }

    @Test
    void leakyCacheGrowsWithoutBound() {
        LeakyRecommendationCache cache = new LeakyRecommendationCache();
        for (int i = 0; i < 5_000; i++) {
            cache.put("k" + i, entry());
        }
        CacheStats stats = cache.stats();
        assertEquals("leaky", stats.mode());
        assertEquals(5_000, stats.size());
        assertEquals(0, stats.evictions());
        assertEquals(-1, stats.maxEntries());
        assertTrue(cache.get("k0").isPresent(), "nothing is ever evicted");
    }

    @Test
    void concurrentPutsNeverExceedTheBound() throws Exception {
        final int bound = 50;
        final int threads = 4;
        final int putsPerThread = 2_000;
        BoundedRecommendationCache cache = new BoundedRecommendationCache(bound);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger oversize = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int thread = t;
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < putsPerThread; i++) {
                        cache.put("t" + thread + "-" + i, entry());
                        if (cache.stats().size() > bound) {
                            oversize.incrementAndGet();
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(60, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(0, oversize.get(), "the bound was exceeded while threads were running");
        CacheStats stats = cache.stats();
        assertEquals(bound, stats.size());
        assertEquals(threads * putsPerThread - bound, stats.evictions());
    }

    @Test
    void configurationHonoursModeAndGuardsTheLeakyBaseline() {
        CacheConfig config = new CacheConfig();
        assertInstanceOf(BoundedRecommendationCache.class, config.recommendationCache("bounded", 10, false));
        assertInstanceOf(LeakyRecommendationCache.class, config.recommendationCache("leaky", 10, true));
        assertThrows(IllegalStateException.class, () -> config.recommendationCache("leaky", 10, false));
        assertThrows(IllegalStateException.class, () -> config.recommendationCache("bogus", 10, true));
        assertFalse(config.recommendationCache("bounded", 10, false) instanceof LeakyRecommendationCache);
    }
}
`````

## `src/test/java/com/senior/booknest/catalog/CsvImporterTest.java`

`````java
package com.senior.booknest.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class CsvImporterTest {

    private static final String H = CsvImporter.HEADER + "\n";

    /** 20 books, so the next id is 21 and SKUs BN-000001..BN-000020 are taken. */
    private final CatalogSnapshot base = new CatalogSnapshot(1, SyntheticData.books(20));

    @Test
    void acceptsValidRowsAndAssignsSequentialIds() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "NEW-1,Alpha Book,Ann Author,FICTION,2001,12900,45\n"
                        + "NEW-2,Beta Book,Bob Writer,science,1999,9900,10\n", base);
        assertEquals(2, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
        assertEquals(21L, outcome.accepted().get(0).id());
        assertEquals(22L, outcome.accepted().get(1).id());
        assertEquals(Genre.SCIENCE, outcome.accepted().get(1).genre());
    }

    @Test
    void rejectsAWrongOrMissingHeader() {
        assertThrows(IllegalArgumentException.class, () -> CsvImporter.parse("sku,title\nA,B\n", base));
        assertThrows(IllegalArgumentException.class, () -> CsvImporter.parse("", base));
    }

    @Test
    void honoursQuotedFieldsWithCommasAndDoubledQuotes() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "Q-1,\"Hello, World\",\"Doe, \"\"Jo\"\"\",FICTION,2000,1000,30\n", base);
        assertEquals(1, outcome.accepted().size());
        assertEquals("Hello, World", outcome.accepted().get(0).title());
        assertEquals("Doe, \"Jo\"", outcome.accepted().get(0).author());
    }

    @Test
    void ignoresALeadingByteOrderMark() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                "\uFEFF" + H + "BOM-1,With Bom,Ann Author,FICTION,2000,1000,30\n", base);
        assertEquals(1, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
    }

    @Test
    void acceptsWindowsLineEndings() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                CsvImporter.HEADER + "\r\n"
                        + "CR-1,First,Ann Author,FICTION,2000,1000,30\r\n"
                        + "CR-2,Second,Ann Author,HISTORY,2001,1100,31\r\n", base);
        assertEquals(2, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
    }

    @Test
    void skipsBlankLinesAndWhitespaceOnlyLines() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "\n" + "BL-1,First,Ann Author,FICTION,2000,1000,30\n" + "   \n\n"
                        + "BL-2,Second,Ann Author,FICTION,2000,1000,30\n", base);
        assertEquals(2, outcome.accepted().size());
        assertEquals(0, outcome.rejected());
    }

    @Test
    void trimsNumericFields() {
        CsvImporter.Outcome outcome = CsvImporter.parse(
                H + "T-1,Padded,Ann Author,FICTION, 2001 , 1500 , 40 \n", base);
        assertEquals(1, outcome.accepted().size());
        Book book = outcome.accepted().get(0);
        assertEquals(2001, book.year());
        assertEquals(1500, book.priceMinor());
        assertEquals(40, book.ratingTenths());
    }

    @Test
    void rejectsInvalidRowsWithAMessageEach() {
        CsvImporter.Outcome outcome = CsvImporter.parse(H
                + "B-1,T,A,POETRY,2000,1000,30\n"
                + "B-2,T,A,FICTION,1200,1000,30\n"
                + "B-3,T,A,FICTION,2000,-5,30\n"
                + "B-4,T,A,FICTION,2000,1000,9\n"
                + "bad sku!,T,A,FICTION,2000,1000,30\n"
                + "B-6,T,A,FICTION,2000,1000\n"
                + "B-7,,A,FICTION,2000,1000,30\n"
                + "B-8,T,A,FICTION,abc,1000,30\n", base);
        assertTrue(outcome.accepted().isEmpty());
        assertEquals(8, outcome.rejected());
        List<String> errors = outcome.errors();
        assertEquals(8, errors.size());
        assertTrue(errors.get(0).startsWith("record 1:") && errors.get(0).contains("unknown genre"), errors.get(0));
        assertTrue(errors.get(1).contains("year must be an integer 1450-2100"), errors.get(1));
        assertTrue(errors.get(2).contains("priceMinor"), errors.get(2));
        assertTrue(errors.get(3).contains("ratingTenths"), errors.get(3));
        assertTrue(errors.get(4).contains("sku must match"), errors.get(4));
        assertTrue(errors.get(5).contains("expected 7 fields but found 6"), errors.get(5));
        assertTrue(errors.get(6).contains("title must be 1-120"), errors.get(6));
        assertTrue(errors.get(7).contains("year must be an integer"), errors.get(7));
    }

    @Test
    void rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile() {
        CsvImporter.Outcome outcome = CsvImporter.parse(H
                + "BN-000001,Clash,Ann Author,FICTION,2000,1000,30\n"
                + "D-1,First,Ann Author,FICTION,2000,1000,30\n"
                + "D-1,Second,Ann Author,FICTION,2000,1000,30\n", base);
        assertEquals(1, outcome.accepted().size());
        assertEquals("D-1", outcome.accepted().get(0).sku());
        assertEquals("First", outcome.accepted().get(0).title());
        assertEquals(2, outcome.rejected());
        assertTrue(outcome.errors().get(0).contains("duplicate sku BN-000001"), outcome.errors().get(0));
        assertTrue(outcome.errors().get(1).contains("duplicate sku D-1"), outcome.errors().get(1));
    }

    @Test
    void anUnterminatedQuoteIsAnError() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.parse(H + "Q-1,\"never closed,FICTION,2000,1000,30\n", base));
        assertTrue(e.getMessage().contains("unterminated"), e.getMessage());
    }

    @Test
    void reportsAtMostTenErrorsButCountsAllRejections() {
        StringBuilder csv = new StringBuilder(H);
        for (int i = 0; i < 15; i++) {
            csv.append("E-").append(i).append(",T,A,POETRY,2000,1000,30\n");
        }
        CsvImporter.Outcome outcome = CsvImporter.parse(csv.toString(), base);
        assertEquals(15, outcome.rejected());
        assertEquals(10, outcome.errors().size());
    }

    @Test
    void tokenisingStopsOnceTheRowLimitIsExceeded() {
        StringBuilder csv = new StringBuilder(H);
        for (int i = 0; i <= CsvImporter.MAX_ROWS; i++) {
            csv.append(",\n");
        }
        String text = csv.toString();
        IllegalArgumentException direct = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.records(text, CsvImporter.MAX_ROWS + 1));
        assertTrue(direct.getMessage().contains("too many rows"), direct.getMessage());
        assertThrows(IllegalArgumentException.class, () -> CsvImporter.parse(text, base));
    }

    @Test
    void exactlyTheMaximumNumberOfRowsIsTokenisedAndParsed() {
        StringBuilder csv = new StringBuilder(H);
        for (int i = 0; i < CsvImporter.MAX_ROWS; i++) {
            csv.append(",\n");
        }
        String text = csv.toString();
        assertEquals(CsvImporter.MAX_ROWS + 1, CsvImporter.records(text, CsvImporter.MAX_ROWS + 1).size());
        CsvImporter.Outcome outcome = CsvImporter.parse(text, base);
        assertTrue(outcome.accepted().isEmpty());
        assertEquals(CsvImporter.MAX_ROWS, outcome.rejected());
    }

    @Test
    void storeBumpsTheVersionOnlyWhenSomethingIsAccepted() {
        CatalogStore store = new CatalogStore(100, 0);
        long before = store.snapshot().version();
        String csv = H + "S-1,Stored,Ann Author,FICTION,2001,12900,45\n";

        ImportReport first = store.importCsv(csv);
        assertEquals(1, first.accepted());
        assertEquals(0, first.rejected());
        assertEquals(101, first.totalBooks());
        assertEquals(before + 1, store.snapshot().version());
        assertEquals("S-1", store.snapshot().byId(101).sku());

        ImportReport second = store.importCsv(csv);
        assertEquals(0, second.accepted());
        assertEquals(1, second.rejected());
        assertEquals(before + 1, store.snapshot().version());
        assertEquals(101, store.snapshot().size());

        ImportReport headerOnly = store.importCsv(H);
        assertEquals(0, headerOnly.accepted());
        assertEquals(before + 1, store.snapshot().version());
    }

    @Test
    void storeRefusesAnImportThatWouldExceedTheCatalogueCeiling() {
        CatalogStore store = new CatalogStore(CatalogStore.MAX_BOOKS - 5, 0);
        int sizeBefore = store.snapshot().size();
        long versionBefore = store.snapshot().version();
        StringBuilder csv = new StringBuilder(H);
        for (int i = 1; i <= 10; i++) {
            csv.append("Z-").append(i).append(",Ceiling Book,Ann Author,FICTION,2000,1000,30\n");
        }
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> store.importCsv(csv.toString()));
        assertTrue(e.getMessage().contains("limit"), e.getMessage());
        assertEquals(sizeBefore, store.snapshot().size());
        assertEquals(versionBefore, store.snapshot().version());
    }
}
`````

## `src/test/java/com/senior/booknest/catalog/SyntheticDataTest.java`

`````java
package com.senior.booknest.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SyntheticDataTest {

    @Test
    void generationIsDeterministic() {
        assertEquals(SyntheticData.books(500), SyntheticData.books(500));
        assertEquals(SyntheticData.customers(100), SyntheticData.customers(100));
    }

    @Test
    void producesTheSpecifiedFixtureSizes() {
        assertEquals(10_000, SyntheticData.books(10_000).size());
        assertEquals(100, SyntheticData.customers(100).size());
        assertTrue(SyntheticData.books(0).isEmpty());
        assertTrue(SyntheticData.customers(0).isEmpty());
    }

    @Test
    void idsAreDenseFromOneAndSkusAreFormatted() {
        List<Book> books = SyntheticData.books(10_000);
        for (int i = 0; i < books.size(); i++) {
            assertEquals(i + 1L, books.get(i).id());
            assertEquals(String.format("BN-%06d", i + 1), books.get(i).sku());
        }
        assertEquals("BN-000001", books.get(0).sku());
        assertEquals("BN-010000", books.get(9_999).sku());
        List<Customer> customers = SyntheticData.customers(100);
        for (int i = 0; i < customers.size(); i++) {
            assertEquals(i + 1L, customers.get(i).id());
        }
    }

    @Test
    void numericFieldsStayInTheirDocumentedRanges() {
        for (Book book : SyntheticData.books(10_000)) {
            assertTrue(book.year() >= 1950 && book.year() <= 2024, "year " + book.year());
            assertTrue(book.priceMinor() >= 799 && book.priceMinor() <= 4998, "price " + book.priceMinor());
            assertTrue(book.ratingTenths() >= 20 && book.ratingTenths() <= 50, "rating " + book.ratingTenths());
        }
    }

    @Test
    void everyGenreAppearsAndCustomersPreferDifferentGenres() {
        Set<Genre> bookGenres = EnumSet.noneOf(Genre.class);
        for (Book book : SyntheticData.books(1_000)) {
            bookGenres.add(book.genre());
        }
        assertEquals(EnumSet.allOf(Genre.class), bookGenres);
        Set<Genre> favourites = new HashSet<>();
        for (Customer customer : SyntheticData.customers(100)) {
            favourites.add(customer.favoriteGenre());
            assertFalse(customer.name().isBlank());
        }
        assertEquals(EnumSet.allOf(Genre.class), favourites);
    }

    @Test
    void negativeCountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SyntheticData.books(-1));
        assertThrows(IllegalArgumentException.class, () -> SyntheticData.customers(-1));
    }

    @Test
    void titlesAndAuthorsHaveSearchableText() {
        boolean someTitleHasOfThe = false;
        for (Book book : SyntheticData.books(1_000)) {
            assertFalse(book.title().isBlank());
            assertFalse(book.author().isBlank());
            assertFalse(Tokens.of(Tokens.textOf(book)).isEmpty());
            if (Tokens.of(Tokens.textOf(book)).containsAll(List.of("of", "the"))) {
                someTitleHasOfThe = true;
            }
        }
        assertTrue(someTitleHasOfThe, "at least one title must contain both 'of' and 'the'");
    }
}
`````

## `src/test/java/com/senior/booknest/recommend/RecommendationServiceTest.java`

`````java
package com.senior.booknest.recommend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.booknest.api.ApiException;
import com.senior.booknest.cache.BoundedRecommendationCache;
import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.CsvImporter;
import com.senior.booknest.catalog.Genre;

class RecommendationServiceTest {

    private CatalogStore store;
    private BoundedRecommendationCache cache;
    private RecommendationService service;

    @BeforeEach
    void setUp() {
        store = new CatalogStore(1_000, 20);
        cache = new BoundedRecommendationCache(50);
        service = new RecommendationService(store, cache, 16);
    }

    /** The documented score, written out independently of the production code. */
    private static int expectedScore(Book book, Genre favourite) {
        return book.ratingTenths() * 10 + (book.genre() == favourite ? 150 : 0) + Math.max(0, book.year() - 2000);
    }

    @Test
    void firstCallMissesAndSecondCallHitsWithIdenticalItems() {
        Recommendation first = service.recommend(1, 10, "s1");
        Recommendation second = service.recommend(1, 10, "s1");
        assertFalse(first.cacheHit());
        assertTrue(second.cacheHit());
        assertEquals(10, first.items().size());
        assertEquals(first.items(), second.items());
        assertEquals(1L, first.catalogVersion());
        assertEquals(1L, first.customerId());
    }

    @Test
    void sessionAndLimitArePartsOfTheCacheKey() {
        assertFalse(service.recommend(1, 10, "a").cacheHit());
        assertFalse(service.recommend(1, 10, "b").cacheHit());
        assertTrue(service.recommend(1, 10, "a").cacheHit());
        assertFalse(service.recommend(1, 5, "a").cacheHit());
        assertFalse(service.recommend(2, 10, "a").cacheHit());
        assertEquals(4, cache.stats().size());
    }

    @Test
    void resultsFollowTheDocumentedScoreAndTieBreak() {
        for (long customerId = 1; customerId <= 5; customerId++) {
            Genre favourite = store.customer(customerId).orElseThrow().favoriteGenre();
            List<Book> expected = store.snapshot().books().stream()
                    .sorted(Comparator.<Book>comparingInt(book -> -expectedScore(book, favourite))
                            .thenComparingLong(Book::id))
                    .limit(7)
                    .toList();
            Recommendation actual = service.recommend(customerId, 7, "order-" + customerId);
            assertEquals(expected, actual.items(), "customer " + customerId);
        }
    }

    @Test
    void scoreIsIntegerRatingPlusGenreBonusPlusRecency() {
        Book recent = new Book(1, "X-1", "T", "A", Genre.FICTION, 2010, 1000, 45);
        assertEquals(450 + 150 + 10, RecommendationService.score(recent, Genre.FICTION));
        assertEquals(450 + 10, RecommendationService.score(recent, Genre.SCIENCE));
        Book old = new Book(2, "X-2", "T", "A", Genre.FICTION, 1990, 1000, 45);
        assertEquals(450, RecommendationService.score(old, Genre.SCIENCE));
        assertEquals(600, RecommendationService.score(old, Genre.FICTION));
    }

    @Test
    void unknownCustomerIsA404() {
        ApiException e = assertThrows(ApiException.class, () -> service.recommend(999, 10, "s"));
        assertEquals(404, e.status());
        assertEquals("customer_not_found", e.code());
    }

    @Test
    void anImportChangesTheCatalogueVersionAndThereforeTheCacheKey() {
        assertFalse(service.recommend(1, 10, "v").cacheHit());
        assertTrue(service.recommend(1, 10, "v").cacheHit());
        store.importCsv(CsvImporter.HEADER + "\nR-1,Recommended Extra,Zed Author,FICTION,2024,1000,50\n");
        Recommendation afterImport = service.recommend(1, 10, "v");
        assertFalse(afterImport.cacheHit(), "a new catalogue version must not be served from the old key");
        assertEquals(2L, afterImport.catalogVersion());
    }

    @Test
    void limitIsHonouredAndSmallCataloguesReturnEverything() {
        assertEquals(1, service.recommend(1, 1, "l").items().size());
        assertEquals(50, service.recommend(1, 50, "l").items().size());
        RecommendationService tiny = new RecommendationService(new CatalogStore(3, 1), new BoundedRecommendationCache(5), 0);
        assertEquals(3, tiny.recommend(1, 10, "t").items().size());
    }

    @Test
    void manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound() {
        for (int i = 0; i < 300; i++) {
            service.recommend(1, 10, "session-" + i);
        }
        assertEquals(50, cache.stats().size());
        assertEquals(250, cache.stats().evictions());
    }

    @Test
    void paddingMustBeWithinItsDocumentedRange() {
        assertThrows(IllegalArgumentException.class, () -> new RecommendationService(store, cache, -1));
        assertThrows(IllegalArgumentException.class, () -> new RecommendationService(store, cache, 2_000_000));
    }
}
`````

## `src/test/java/com/senior/booknest/search/SearchEquivalenceTest.java`

`````java
package com.senior.booknest.search;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.Genre;
import com.senior.booknest.catalog.SyntheticData;
import com.senior.booknest.catalog.Tokens;

class SearchEquivalenceTest {

    private static final int SIZE = 2_000;

    private final CatalogSnapshot snapshot = new CatalogSnapshot(1, SyntheticData.books(SIZE));
    private final BookSearch linear = new LinearBookSearch();
    private final BookSearch indexed = new IndexedBookSearch();

    private void assertSameResults(String text, Genre genre, int limit, int offset) {
        SearchQuery query = new SearchQuery(text, genre, limit, offset);
        SearchResult fromLinear = linear.search(snapshot, query);
        SearchResult fromIndexed = indexed.search(snapshot, query);
        String label = "q='" + text + "' genre=" + genre + " limit=" + limit + " offset=" + offset;
        assertEquals(fromLinear.total(), fromIndexed.total(), "total for " + label);
        assertEquals(fromLinear.items(), fromIndexed.items(), "items for " + label);
    }

    @Test
    void enginesReturnIdenticalResultsForManyQueries() {
        String[] texts = {
            "", "garden", "the garden", "zzzunknown", "GARDEN", "garden!!!", "garden, river", "of the",
            "archer", "garden garden", "  the   of  ", "Silent Orchard", "1950", "bn"
        };
        for (String text : texts) {
            assertSameResults(text, null, 20, 0);
            assertSameResults(text, null, 100, 0);
        }
        assertTrue(texts.length >= 12);
    }

    @Test
    void enginesAgreeWithGenreFiltersAndPaging() {
        for (Genre genre : Genre.values()) {
            assertSameResults("garden", genre, 20, 0);
            assertSameResults("", genre, 50, 0);
        }
        assertSameResults("the", null, 10, 5);
        assertSameResults("the", null, 10, 1_000);
        assertSameResults("the", null, 5, 10_000);
        assertSameResults("of the", Genre.FICTION, 3, 1);
    }

    @Test
    void queriesThatShouldMatchActuallyMatch() {
        SearchQuery garden = new SearchQuery("garden", null, 100, 0);
        assertTrue(indexed.search(snapshot, garden).total() > 0, "'garden' must match something");
        SearchQuery ofThe = new SearchQuery("of the", null, 100, 0);
        assertTrue(indexed.search(snapshot, ofThe).total() > 0, "'of the' must match something");
        SearchQuery none = new SearchQuery("zzzunknown", null, 100, 0);
        assertEquals(0, indexed.search(snapshot, none).total());
        assertTrue(indexed.search(snapshot, none).items().isEmpty());
    }

    @Test
    void emptyQueryMatchesTheWholeCatalogue() {
        SearchQuery all = new SearchQuery("", null, 100, 0);
        assertEquals(SIZE, indexed.search(snapshot, all).total());
        assertEquals(SIZE, linear.search(snapshot, all).total());
        for (Genre genre : Genre.values()) {
            long expected = snapshot.books().stream().filter(book -> book.genre() == genre).count();
            SearchQuery query = new SearchQuery("", genre, 100, 0);
            assertEquals((int) expected, indexed.search(snapshot, query).total(), "genre " + genre);
            assertEquals((int) expected, linear.search(snapshot, query).total(), "genre " + genre);
        }
    }

    @Test
    void resultsAreOrderedByRatingDescendingThenIdAscending() {
        SearchResult result = indexed.search(snapshot, new SearchQuery("the", null, 100, 0));
        List<Book> items = result.items();
        assertTrue(items.size() > 1);
        for (int i = 1; i < items.size(); i++) {
            Book previous = items.get(i - 1);
            Book current = items.get(i);
            assertTrue(previous.ratingTenths() >= current.ratingTenths(), "rating order at " + i);
            if (previous.ratingTenths() == current.ratingTenths()) {
                assertTrue(previous.id() < current.id(), "id order at " + i);
            }
        }
    }

    @Test
    void pagesConcatenateToTheFullIndependentlyOrderedList() {
        List<Book> expected = new ArrayList<>();
        for (Book book : snapshot.books()) {
            if (Tokens.of(Tokens.textOf(book)).contains("the")) {
                expected.add(book);
            }
        }
        expected.sort(Comparator.<Book>comparingInt(book -> -book.ratingTenths()).thenComparingLong(Book::id));

        List<Book> paged = new ArrayList<>();
        int total = -1;
        for (int offset = 0; offset <= SearchQuery.MAX_OFFSET; offset += 100) {
            SearchResult page = indexed.search(snapshot, new SearchQuery("the", null, 100, offset));
            total = page.total();
            if (page.items().isEmpty()) {
                break;
            }
            paged.addAll(page.items());
        }
        assertEquals(expected.size(), total);
        assertEquals(expected, paged);
    }

    @Test
    void intersectOfSortedArraysIsCorrect() {
        assertArrayEquals(new int[] {3, 5}, IndexedBookSearch.intersect(new int[] {1, 3, 5, 7}, new int[] {3, 4, 5, 8}));
        assertArrayEquals(new int[0], IndexedBookSearch.intersect(new int[] {1, 2}, new int[] {3, 4}));
        assertArrayEquals(new int[0], IndexedBookSearch.intersect(new int[0], new int[] {1, 2}));
        assertArrayEquals(new int[0], IndexedBookSearch.intersect(new int[] {1, 2}, new int[0]));
        assertArrayEquals(new int[] {1, 2, 3}, IndexedBookSearch.intersect(new int[] {1, 2, 3}, new int[] {1, 2, 3}));
        assertArrayEquals(new int[] {2}, IndexedBookSearch.intersect(new int[] {2}, new int[] {0, 1, 2, 3, 4}));
    }

    @Test
    void searchQueryRejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 101, 0));
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 10, -1));
        assertThrows(IllegalArgumentException.class, () -> new SearchQuery("x", null, 10, 10_001));
        assertEquals("", new SearchQuery(null, null, 10, 0).text());
    }
}
`````

