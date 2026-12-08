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
