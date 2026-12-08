# Source listing A - build, configuration and main code

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-01` (run from the repository root).

Build file, environment template, ignore rules, configuration and every main Java source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `pom.xml` | 56 | `d281d3ce6b8ab7bc164ae47b1ea04a2254d60260140f312ed24b05cdabb58187` |
| 2 | `env.example` | 26 | `83f13ee9afcd539fae366f04cb1cb1bf41b74aeb37ea8db6d00826732799d9c4` |
| 3 | `.gitignore` | 10 | `8630c0270d67ba98a5ca39dbea2ded008b6bcf749610bb76a0fd8750d076a389` |
| 4 | `src/main/java/com/senior/booknest/BookNestApplication.java` | 13 | `4f8f9a936ce5988e258aae0b6ed32ab85eabd779af670ff2ac015776514dd3a8` |
| 5 | `src/main/java/com/senior/booknest/admin/AdminAuth.java` | 35 | `8b8e2290e33e562a66aeb371f2c23b28addf349bcecc8ae588012f8f5829a023` |
| 6 | `src/main/java/com/senior/booknest/admin/AdminController.java` | 88 | `dd81db4924addd7dad27d832214066c8420bebe1e17ff5d35b09c425fc4efd70` |
| 7 | `src/main/java/com/senior/booknest/api/ApiError.java` | 11 | `e2f67562554f42049d53f854249cf2178c631b119f5c478e6320fdd397397bfc` |
| 8 | `src/main/java/com/senior/booknest/api/ApiException.java` | 24 | `e0987094050dd39809f6754ec161d006420e19a774e8178c4b458fa4699d45e1` |
| 9 | `src/main/java/com/senior/booknest/api/ApiExceptionHandler.java` | 43 | `42d9fdc6bcdea376db4614ce6e680a83580696def72a0d84c6fa767df50077da` |
| 10 | `src/main/java/com/senior/booknest/api/BookController.java` | 90 | `239d55ba18cef5adf0d8722b2f164ce477878e0d3a3f1e06ef159fe1dd7b0dbf` |
| 11 | `src/main/java/com/senior/booknest/api/CacheStatsController.java` | 23 | `05ab54c155d3dd527ef39eac244e3734d64cc906052dc10baa74b9ddb06c0c40` |
| 12 | `src/main/java/com/senior/booknest/api/RecommendationController.java` | 42 | `d4b69c3ce3386d506be0d8dff1cc11899830bdc199a7b0c627772c7201f5b108` |
| 13 | `src/main/java/com/senior/booknest/cache/BoundedRecommendationCache.java` | 65 | `0995f219afcd002e42a09f423f621abcc6dae0fc7856fc63863f13738b245265` |
| 14 | `src/main/java/com/senior/booknest/cache/CacheConfig.java` | 28 | `904d39ffb64cd142c48cf0b63222258d4f3712b13ce4a0ccdc4ef4ef078e4d02` |
| 15 | `src/main/java/com/senior/booknest/cache/CacheStats.java` | 14 | `b40bc5ac8c910da9171fc6edfa7177152f1de77a6a513ae987105bd347bd72ec` |
| 16 | `src/main/java/com/senior/booknest/cache/CachedRecommendation.java` | 13 | `05794ded40b3efa72fc5b7de2320a323447a8d8d780abc68ccc270953709ff1e` |
| 17 | `src/main/java/com/senior/booknest/cache/LeakyRecommendationCache.java` | 47 | `eb5b63e9719342a39c4e864fad595d1a88f4c9057fdd8887c75c936e3fda1500` |
| 18 | `src/main/java/com/senior/booknest/cache/RecommendationCache.java` | 16 | `f0b4ecd3d9de3f2e34a16ec6e611f2b1e0fd7b59c2a4ff9977cd990d995e86a0` |
| 19 | `src/main/java/com/senior/booknest/catalog/Book.java` | 16 | `d4de6f1fca87a23bf28122751be349106a61a56fdb5f3731ab00405eadc81122` |
| 20 | `src/main/java/com/senior/booknest/catalog/CatalogSnapshot.java` | 91 | `97e85fb16f7b25643c328e087d35b7deb0ac9a6c2146074bf46b08366eda4729` |
| 21 | `src/main/java/com/senior/booknest/catalog/CatalogStore.java` | 84 | `47df3258d865f0c615299072ffc385419de30c4d6ae7c7197c68a35001a74ab4` |
| 22 | `src/main/java/com/senior/booknest/catalog/CsvImporter.java` | 204 | `5ed9de83e2b37d2b2e6f80717c484499168345e65b8bcf21862db2cb8ad2d15b` |
| 23 | `src/main/java/com/senior/booknest/catalog/Customer.java` | 5 | `6e096317d14bd089049562a9809f113b9eb39623d3f15fdf04857f05c2fc7b78` |
| 24 | `src/main/java/com/senior/booknest/catalog/Genre.java` | 30 | `b55fdb08f7d64129f54b087efc3398c43a6f9cdf105bb0df960da424b8345114` |
| 25 | `src/main/java/com/senior/booknest/catalog/ImportReport.java` | 14 | `c873227d803799eb4a729ebe11181d36b394e45b403b2f8685153f10b723d372` |
| 26 | `src/main/java/com/senior/booknest/catalog/SyntheticData.java` | 87 | `48f91c888e0ac1e515b7ee8f1bf338e1767cf53bfc36bb85c1202157dc6f7918` |
| 27 | `src/main/java/com/senior/booknest/catalog/Tokens.java` | 49 | `60c698f14b9de864c833959dfcf240ba7c1eda11a284a700ef9c0afc218a02fa` |
| 28 | `src/main/java/com/senior/booknest/lab/Cli.java` | 66 | `e50786ce630cb2d318c9b65e03162d460b749b37aa51f2b52044f665bd6d226a` |
| 29 | `src/main/java/com/senior/booknest/lab/GcWorkload.java` | 145 | `dd78ba2a5d52d1d4c50ccd4fe9c54cd667bcad819a0afc02dca78a1adfb26229` |
| 30 | `src/main/java/com/senior/booknest/lab/HotspotMath.java` | 13 | `5618c1265b6f35d91180398af3025934d20532a7ac215148baa0223343514267` |
| 31 | `src/main/java/com/senior/booknest/lab/LabController.java` | 76 | `6bb621a46cfdd25db63e3db2209ece610e585bf880f6094adbd013b4a155a982` |
| 32 | `src/main/java/com/senior/booknest/lab/LoadGenerator.java` | 324 | `0e9197d1c78e12215161fb72ffa6aaca21cd8d0406ac553ea2a8c9460b4bd9c1` |
| 33 | `src/main/java/com/senior/booknest/lab/LookupBenchmark.java` | 113 | `80c8f0e24db61ee899cc6ebf45208c9d00378c736e1a020f981ca5f98bd3dc65` |
| 34 | `src/main/java/com/senior/booknest/lab/OomDrill.java` | 73 | `0631e6935ec1f27b50f5b42da256dd8bfeb201733fbd880a246f000b001e8288` |
| 35 | `src/main/java/com/senior/booknest/lab/SeedCsv.java` | 95 | `db6a605719858b6f074ea3185d0fcfb36a921e0e56d2d53357fea8cc53b64f66` |
| 36 | `src/main/java/com/senior/booknest/recommend/Recommendation.java` | 16 | `5327a975e61ebcc9509550aa1cc22bb07b31a96b2d697bc91cd81a8c52d19876` |
| 37 | `src/main/java/com/senior/booknest/recommend/RecommendationService.java` | 102 | `d79f7f88eb10ad50072b26e93741d1ee74e8e4f744a8239bcb605a0d23d679fd` |
| 38 | `src/main/java/com/senior/booknest/search/BookSearch.java` | 12 | `ea52f916c17f6ba664a882f250740784ba5b91529c9c7c9d73e3e1c3beec1c39` |
| 39 | `src/main/java/com/senior/booknest/search/IndexedBookSearch.java` | 83 | `9fc410a1b94bc4c6223494fcdcccaf8e0262f74e2fcb9f896a7876116f384920` |
| 40 | `src/main/java/com/senior/booknest/search/LinearBookSearch.java` | 36 | `00d28d2e1d098fee03cfb6959fc636d75d40374ededa75b3c6c2a5d2ae80090f` |
| 41 | `src/main/java/com/senior/booknest/search/SearchEngines.java` | 28 | `dae93bec14438e7c0339e78f11ff60458a838d91c8250a9b12ab96b92be75de6` |
| 42 | `src/main/java/com/senior/booknest/search/SearchOrdering.java` | 32 | `2bb292d4c875a69c6ae2b8abee3754d6b582d1d6e7b59919481de4defd1b1ef6` |
| 43 | `src/main/java/com/senior/booknest/search/SearchQuery.java` | 27 | `b3ae8e6efbe3a2565223965a0452a4c22bffe6560fed40380c851f805e534e41` |
| 44 | `src/main/java/com/senior/booknest/search/SearchResult.java` | 14 | `080fbe887ce3a74e05856caf96f37b71c2afbd8d71c156abe61ca5fcd2971eb7` |
| 45 | `src/main/resources/application.properties` | 35 | `b5a2905e173686f05ec2bc53621645734587ae9fa96ba22b17badc291491d093` |

## `pom.xml`

`````xml
<?xml version="1.0" encoding="UTF-8"?>
<!--
  BookNest (Week 01) - single-module Maven build.
  Versions are pinned through the Spring Boot parent. Spring Boot 4.0.0 is the pinned release for this curriculum;
  it has NOT been resolved or built on the generation machine (static generation only). Verify on the Mac first:
  see docs/17-VERIFICATION.md check C-01. No Maven Wrapper is committed: generate it on the Mac (docs/02-SETUP.md).
-->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.0</version>
        <relativePath/>
    </parent>

    <groupId>com.senior</groupId>
    <artifactId>booknest</artifactId>
    <version>1.0.0</version>
    <name>booknest</name>
    <description>Week 01 - BookNest JVM performance laboratory (fictional online bookstore)</description>

    <properties>
        <java.version>21</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>booknest</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
`````

## `env.example`

`````bash
# BookNest (Week 01) environment template.
#
# The spec names this file ".env.example"; the generation tool refuses to write paths starting with ".env", so the
# template is stored as "env.example". On the Mac, if you want the dotted name:  cp env.example .env
# scripts/lib.sh reads KEY=VALUE lines from ".env" (it never sources the file as shell code).
#
# NO SECRETS ARE STORED HERE. The admin token is generated randomly per run by scripts/start.sh into
# .run/admin-token (mode 600). Do not put a token in this file: scripts/start.sh ignores any BOOKNEST_ADMIN_TOKEN
# from here and always generates its own.

# Main port (rule 20000 + week*100 + 1)
BOOKNEST_PORT=20101

# Heap for the application JVM started by scripts/start.sh (G1 default).
BOOKNEST_HEAP=512m

# Fixture size (spec fixture: 10000 books, 100 customers)
BOOKNEST_SEED_BOOKS=10000
BOOKNEST_SEED_CUSTOMERS=100

# Cache sizing for the bounded (LRU) cache
BOOKNEST_CACHE_MAX_ENTRIES=500
BOOKNEST_CACHE_PADDING_BYTES=65536

# There is deliberately no BOOKNEST_ADMIN_TOKEN entry: the application keeps the admin endpoints disabled (503)
# unless scripts/start.sh generates a token for that run.
`````

## `.gitignore`

`````text
target/
.run/
.env
*.hprof
*.jfr
*.log
.idea/
*.iml
.vscode/
.DS_Store
`````

## `src/main/java/com/senior/booknest/BookNestApplication.java`

`````java
package com.senior.booknest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** BookNest: a fictional online bookstore used as a JVM performance laboratory (Week 01). */
@SpringBootApplication
public class BookNestApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookNestApplication.class, args);
    }
}
`````

## `src/main/java/com/senior/booknest/admin/AdminAuth.java`

`````java
package com.senior.booknest.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.senior.booknest.api.ApiException;

/**
 * Token check for the admin endpoints.
 *
 * <p>Secure by default: while {@code booknest.admin.token} is empty the admin endpoints answer 503 to everyone,
 * even a caller that presents a token. With a token configured, a missing or wrong token gives 401. The
 * comparison is constant-time ({@link MessageDigest#isEqual}) so response timing does not leak the token.
 */
@Component
public class AdminAuth {

    private final byte[] token;

    public AdminAuth(@Value("${booknest.admin.token:}") String token) {
        this.token = token.getBytes(StandardCharsets.UTF_8);
    }

    public void require(String presented) {
        if (token.length == 0) {
            throw new ApiException(503, "admin_disabled", "admin endpoints are disabled: no admin token is configured");
        }
        if (presented == null || !MessageDigest.isEqual(token, presented.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, "unauthorized", "missing or invalid admin token");
        }
    }
}
`````

## `src/main/java/com/senior/booknest/admin/AdminController.java`

`````java
package com.senior.booknest.admin;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.api.ApiException;
import com.senior.booknest.cache.RecommendationCache;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.ImportReport;

import jakarta.servlet.http.HttpServletRequest;

/** Token-protected administration: catalogue CSV import and cache reset. */
@RestController
public class AdminController {

    /** Maximum accepted request body: 5 MiB. */
    static final int MAX_BODY_BYTES = 5 * 1024 * 1024;

    private static final Logger LOG = Logger.getLogger(AdminController.class.getName());

    private final AdminAuth auth;
    private final CatalogStore store;
    private final RecommendationCache cache;

    public AdminController(AdminAuth auth, CatalogStore store, RecommendationCache cache) {
        this.auth = auth;
        this.store = store;
        this.cache = cache;
    }

    /**
     * Imports books from CSV. The body must be {@code text/csv} (parameters such as charset are allowed), at most
     * 5 MiB, with the header exactly {@code sku,title,author,genre,year,priceMinor,ratingTenths}. Rows whose SKU
     * already exists are rejected, which makes re-sending the same file harmless.
     */
    @PostMapping("/admin/import")
    public ImportReport importCsv(
            @RequestHeader(name = "X-Admin-Token", required = false) String token,
            HttpServletRequest request) throws IOException {
        auth.require(token);
        String contentType = request.getContentType();
        String mediaType = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT).split(";", 2)[0].trim();
        if (!mediaType.equals("text/csv")) {
            throw new ApiException(415, "unsupported_media_type", "Content-Type must be text/csv");
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new ApiException(413, "payload_too_large", "body exceeds " + MAX_BODY_BYTES + " bytes");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body)).toString();
        } catch (CharacterCodingException e) {
            throw new ApiException(400, "invalid_csv", "body is not valid UTF-8");
        }
        try {
            ImportReport report = store.importCsv(text);
            LOG.info("admin import: bytes=" + body.length + " report=" + report);
            return report;
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_csv", e.getMessage());
        }
    }

    /** Empties the recommendation cache (scenarios use it to start from a known state). */
    @PostMapping("/admin/cache/clear")
    public Map<String, String> clearCache(
            @RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        cache.clear();
        LOG.info("admin cache clear");
        return Map.of("status", "cleared");
    }
}
`````

## `src/main/java/com/senior/booknest/api/ApiError.java`

`````java
package com.senior.booknest.api;

/**
 * The single error body shape of the API. It never contains stack traces, class names or internal paths.
 *
 * @param status  HTTP status code
 * @param error   stable machine-readable code, for example {@code invalid_parameter}
 * @param message human-readable explanation that is safe to show to a client
 */
public record ApiError(int status, String error, String message) {
}
`````

## `src/main/java/com/senior/booknest/api/ApiException.java`

`````java
package com.senior.booknest.api;

/** A client-visible error with an HTTP status, a stable machine code and a message that is safe to show. */
public final class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }
}
`````

## `src/main/java/com/senior/booknest/api/ApiExceptionHandler.java`

`````java
package com.senior.booknest.api;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every failure into the {@link ApiError} body. Extending {@link ResponseEntityExceptionHandler} keeps the
 * framework's correct statuses for standard MVC problems (404 unknown path, 400 bad parameter type, 405, 415 ...);
 * only the body is replaced. Unexpected exceptions become a generic 500 and are logged server-side only.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ApiExceptionHandler.class.getName());

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException e) {
        return ResponseEntity.status(e.status()).body(new ApiError(e.status(), e.code(), e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e) {
        LOG.log(Level.SEVERE, "unexpected error", e);
        return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String reason = statusCode instanceof HttpStatus status ? status.getReasonPhrase() : "request error";
        return ResponseEntity.status(statusCode).headers(headers)
                .body(new ApiError(statusCode.value(), "request_error", reason));
    }
}
`````

## `src/main/java/com/senior/booknest/api/BookController.java`

`````java
package com.senior.booknest.api;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.Genre;
import com.senior.booknest.search.BookSearch;
import com.senior.booknest.search.SearchEngines;
import com.senior.booknest.search.SearchQuery;
import com.senior.booknest.search.SearchResult;

/** Catalogue search and lookup. */
@RestController
public class BookController {

    private static final int MAX_QUERY_LENGTH = 100;

    /** Response of {@code GET /books}. */
    public record BooksResponse(
            int total, int limit, int offset, String engine, long catalogVersion, List<Book> items) {
    }

    private final CatalogStore store;
    private final SearchEngines engines;
    private final boolean labEnabled;

    public BookController(
            CatalogStore store, SearchEngines engines, @Value("${booknest.lab.enabled:false}") boolean labEnabled) {
        this.store = store;
        this.engines = engines;
        this.labEnabled = labEnabled;
    }

    /**
     * Searches by free text (all tokens must match title or author), optional genre, paged.
     * The {@code engine} override (linear|indexed) exists only in lab mode and is refused (400) otherwise.
     */
    @GetMapping("/books")
    public BooksResponse search(
            @RequestParam(name = "q", defaultValue = "") String q,
            @RequestParam(name = "genre", required = false) String genre,
            @RequestParam(name = "limit", defaultValue = "20") int limit,
            @RequestParam(name = "offset", defaultValue = "0") int offset,
            @RequestParam(name = "engine", required = false) String engine) {
        if (q.length() > MAX_QUERY_LENGTH) {
            throw new ApiException(400, "invalid_parameter", "q must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        Genre genreFilter = null;
        if (genre != null && !genre.isBlank()) {
            genreFilter = Genre.parse(genre)
                    .orElseThrow(() -> new ApiException(400, "invalid_parameter", "unknown genre"));
        }
        SearchQuery query;
        try {
            query = new SearchQuery(q, genreFilter, limit, offset);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_parameter", e.getMessage());
        }
        BookSearch search = engines.indexed();
        if (engine != null) {
            if (!labEnabled) {
                throw new ApiException(400, "invalid_parameter", "the engine override is available only in lab mode");
            }
            search = engines.byName(engine);
            if (search == null) {
                throw new ApiException(400, "invalid_parameter", "engine must be linear or indexed");
            }
        }
        CatalogSnapshot snapshot = store.snapshot();
        SearchResult result = search.search(snapshot, query);
        return new BooksResponse(result.total(), limit, offset, search.name(), snapshot.version(), result.items());
    }

    @GetMapping("/books/{id}")
    public Book byId(@PathVariable("id") long id) {
        Book book = store.snapshot().byId(id);
        if (book == null) {
            throw new ApiException(404, "book_not_found", "no book with id " + id);
        }
        return book;
    }
}
`````

## `src/main/java/com/senior/booknest/api/CacheStatsController.java`

`````java
package com.senior.booknest.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.cache.CacheStats;
import com.senior.booknest.cache.RecommendationCache;

/** Read-only visibility into the recommendation cache (bounded-size evidence for the acceptance criteria). */
@RestController
public class CacheStatsController {

    private final RecommendationCache cache;

    public CacheStatsController(RecommendationCache cache) {
        this.cache = cache;
    }

    @GetMapping("/cache/stats")
    public CacheStats stats() {
        return cache.stats();
    }
}
`````

## `src/main/java/com/senior/booknest/api/RecommendationController.java`

`````java
package com.senior.booknest.api;

import java.util.regex.Pattern;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.recommend.Recommendation;
import com.senior.booknest.recommend.RecommendationService;

/** Personalised recommendations. */
@RestController
public class RecommendationController {

    private static final Pattern SESSION = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    /**
     * @param customerId customer id (1..100 in the default fixture)
     * @param limit      1..50, default 10
     * @param session    opaque client session label, 1-64 characters of [A-Za-z0-9_-]; part of the cache key
     */
    @GetMapping("/recommendations")
    public Recommendation recommendations(
            @RequestParam(name = "customerId") long customerId,
            @RequestParam(name = "limit", defaultValue = "10") int limit,
            @RequestParam(name = "session", defaultValue = "default") String session) {
        if (limit < 1 || limit > RecommendationService.MAX_LIMIT) {
            throw new ApiException(400, "invalid_parameter", "limit must be 1.." + RecommendationService.MAX_LIMIT);
        }
        if (!SESSION.matcher(session).matches()) {
            throw new ApiException(400, "invalid_parameter", "session must match [A-Za-z0-9_-]{1,64}");
        }
        return service.recommend(customerId, limit, session);
    }
}
`````

## `src/main/java/com/senior/booknest/cache/BoundedRecommendationCache.java`

`````java
package com.senior.booknest.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The CORRECT implementation: a least-recently-used cache with a hard entry bound, built on an access-ordered
 * {@link LinkedHashMap}. Every operation is {@code synchronized}; the critical sections are O(1), so a single
 * lock is adequate at this scale (a striped or Caffeine-style cache is discussed in docs/18).
 */
public final class BoundedRecommendationCache implements RecommendationCache {

    private final int maxEntries;
    private final LinkedHashMap<String, CachedRecommendation> map;
    private long hits;
    private long misses;
    private long evictions;

    public BoundedRecommendationCache(int maxEntries) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be at least 1");
        }
        this.maxEntries = maxEntries;
        this.map = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CachedRecommendation> eldest) {
                if (size() > BoundedRecommendationCache.this.maxEntries) {
                    BoundedRecommendationCache.this.evictions++;
                    return true;
                }
                return false;
            }
        };
    }

    @Override
    public synchronized Optional<CachedRecommendation> get(String key) {
        CachedRecommendation value = map.get(key);
        if (value == null) {
            misses++;
            return Optional.empty();
        }
        hits++;
        return Optional.of(value);
    }

    @Override
    public synchronized void put(String key, CachedRecommendation value) {
        map.put(key, value);
    }

    @Override
    public synchronized void clear() {
        map.clear();
        hits = 0;
        misses = 0;
        evictions = 0;
    }

    @Override
    public synchronized CacheStats stats() {
        return new CacheStats("bounded", hits, misses, evictions, map.size(), maxEntries);
    }
}
`````

## `src/main/java/com/senior/booknest/cache/CacheConfig.java`

`````java
package com.senior.booknest.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Chooses the cache implementation from booknest.cache.mode. Secure default: bounded. */
@Configuration
public class CacheConfig {

    @Bean
    RecommendationCache recommendationCache(
            @Value("${booknest.cache.mode:bounded}") String mode,
            @Value("${booknest.cache.max-entries:500}") int maxEntries,
            @Value("${booknest.lab.enabled:false}") boolean labEnabled) {
        return switch (mode) {
            case "bounded" -> new BoundedRecommendationCache(maxEntries);
            case "leaky" -> {
                if (!labEnabled) {
                    throw new IllegalStateException(
                            "booknest.cache.mode=leaky is a lab-only flawed baseline; also set booknest.lab.enabled=true");
                }
                yield new LeakyRecommendationCache();
            }
            default -> throw new IllegalStateException("booknest.cache.mode must be bounded or leaky, was: " + mode);
        };
    }
}
`````

## `src/main/java/com/senior/booknest/cache/CacheStats.java`

`````java
package com.senior.booknest.cache;

/**
 * Point-in-time cache statistics.
 *
 * @param mode       "bounded" or "leaky"
 * @param hits       lookups that found an entry
 * @param misses     lookups that did not
 * @param evictions  entries removed to honour the bound (always 0 for the leaky cache)
 * @param size       current number of entries
 * @param maxEntries the bound, or -1 when unbounded
 */
public record CacheStats(String mode, long hits, long misses, long evictions, int size, int maxEntries) {
}
`````

## `src/main/java/com/senior/booknest/cache/CachedRecommendation.java`

`````java
package com.senior.booknest.cache;

import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * A cached recommendation list. {@code padding} is deliberate ballast (booknest.cache.padding-bytes) so that
 * each entry has a realistic, tunable memory footprint; it makes leaks visible in a heap histogram and in heap
 * usage after a forced GC without needing millions of requests.
 */
public record CachedRecommendation(long catalogVersion, List<Book> books, byte[] padding) {
}
`````

## `src/main/java/com/senior/booknest/cache/LeakyRecommendationCache.java`

`````java
package com.senior.booknest.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * FLAWED BASELINE (intentional memory leak): an unbounded map. Because the cache key includes the caller's
 * {@code session} value, an unbounded set of distinct sessions produces an unbounded set of entries, each
 * retaining its padding. Nothing is ever evicted. It is selectable only when booknest.lab.enabled=true
 * (see {@link CacheConfig}) and exists so that scenario S01-01 can show, with a heap histogram and heap-after-GC
 * numbers, what an unbounded cache does and how the bounded cache fixes it.
 */
public final class LeakyRecommendationCache implements RecommendationCache {

    private final Map<String, CachedRecommendation> map = new HashMap<>();
    private long hits;
    private long misses;

    @Override
    public synchronized Optional<CachedRecommendation> get(String key) {
        CachedRecommendation value = map.get(key);
        if (value == null) {
            misses++;
            return Optional.empty();
        }
        hits++;
        return Optional.of(value);
    }

    @Override
    public synchronized void put(String key, CachedRecommendation value) {
        map.put(key, value);
    }

    @Override
    public synchronized void clear() {
        map.clear();
        hits = 0;
        misses = 0;
    }

    @Override
    public synchronized CacheStats stats() {
        return new CacheStats("leaky", hits, misses, 0, map.size(), -1);
    }
}
`````

## `src/main/java/com/senior/booknest/cache/RecommendationCache.java`

`````java
package com.senior.booknest.cache;

import java.util.Optional;

/** A cache of recommendation lists keyed by a string. Implementations are thread-safe. */
public interface RecommendationCache {

    Optional<CachedRecommendation> get(String key);

    void put(String key, CachedRecommendation value);

    /** Removes every entry; statistics counters are reset as well. */
    void clear();

    CacheStats stats();
}
`````

## `src/main/java/com/senior/booknest/catalog/Book.java`

`````java
package com.senior.booknest.catalog;

/**
 * An immutable catalogue entry. Money is integer minor units (priceMinor = 1299 means 12.99 in the simulated
 * currency); rating is integer tenths (45 means 4.5) so that scoring never needs floating point.
 */
public record Book(
        long id,
        String sku,
        String title,
        String author,
        Genre genre,
        int year,
        int priceMinor,
        int ratingTenths) {
}
`````

## `src/main/java/com/senior/booknest/catalog/CatalogSnapshot.java`

`````java
package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An immutable, internally consistent view of the whole catalogue: the books in id order, an id map, the set of
 * SKUs and an inverted index from token to the ascending positions of the books that contain it.
 *
 * <p>Nothing here is mutated after construction, so any number of request threads may read a snapshot without
 * locking. {@link CatalogStore} publishes a new snapshot through one volatile reference (copy-on-write), which
 * gives readers a safe publication through the Java Memory Model's volatile happens-before edge.
 */
public final class CatalogSnapshot {

    private final long version;
    private final List<Book> books;
    private final Map<Long, Book> byId;
    private final Set<String> skus;
    private final Map<String, int[]> index;
    private final long nextId;

    public CatalogSnapshot(long version, List<Book> books) {
        this.version = version;
        this.books = List.copyOf(books);
        Map<Long, Book> ids = new HashMap<>(Math.max(16, this.books.size() * 2));
        Set<String> skuSet = new HashSet<>(Math.max(16, this.books.size() * 2));
        Map<String, List<Integer>> building = new HashMap<>();
        long max = 0;
        for (int position = 0; position < this.books.size(); position++) {
            Book book = this.books.get(position);
            ids.put(book.id(), book);
            skuSet.add(book.sku());
            max = Math.max(max, book.id());
            for (String token : new LinkedHashSet<>(Tokens.of(Tokens.textOf(book)))) {
                building.computeIfAbsent(token, key -> new ArrayList<>()).add(position);
            }
        }
        Map<String, int[]> frozen = new HashMap<>(building.size() * 2);
        for (Map.Entry<String, List<Integer>> entry : building.entrySet()) {
            List<Integer> positions = entry.getValue();
            int[] array = new int[positions.size()];
            for (int i = 0; i < array.length; i++) {
                array[i] = positions.get(i);
            }
            frozen.put(entry.getKey(), array);
        }
        this.byId = Collections.unmodifiableMap(ids);
        this.skus = Collections.unmodifiableSet(skuSet);
        this.index = Collections.unmodifiableMap(frozen);
        this.nextId = max + 1;
    }

    public long version() {
        return version;
    }

    /** Unmodifiable list of all books, in ascending id order. */
    public List<Book> books() {
        return books;
    }

    public int size() {
        return books.size();
    }

    /** The book with this id, or null. */
    public Book byId(long id) {
        return byId.get(id);
    }

    public boolean containsSku(String sku) {
        return skus.contains(sku);
    }

    /** Ascending positions (indexes into {@link #books()}) of books containing the token, or null if none. */
    public int[] postings(String token) {
        return index.get(token);
    }

    /** The id the next imported book receives. */
    public long nextId() {
        return nextId;
    }
}
`````

## `src/main/java/com/senior/booknest/catalog/CatalogStore.java`

`````java
package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Holds the current catalogue snapshot and the customers.
 *
 * <p>Readers call {@link #snapshot()} (one volatile read, no lock). Writers are serialised by
 * {@code synchronized} on {@link #importCsv(String)}; a writer builds a complete new snapshot off to the side and
 * publishes it with a single volatile write, so a reader never sees a half-applied import.
 */
@Component
public class CatalogStore {

    /** Hard ceiling on catalogue size (heap protection for the lab). */
    public static final int MAX_BOOKS = 200_000;
    private static final int MAX_CUSTOMERS = 10_000;

    private volatile CatalogSnapshot snapshot;
    private final List<Customer> customers;
    private final Map<Long, Customer> customerById;

    public CatalogStore(
            @Value("${booknest.seed.books:10000}") int seedBooks,
            @Value("${booknest.seed.customers:100}") int seedCustomers) {
        if (seedBooks < 0 || seedBooks > MAX_BOOKS) {
            throw new IllegalArgumentException("booknest.seed.books must be 0.." + MAX_BOOKS);
        }
        if (seedCustomers < 0 || seedCustomers > MAX_CUSTOMERS) {
            throw new IllegalArgumentException("booknest.seed.customers must be 0.." + MAX_CUSTOMERS);
        }
        this.snapshot = new CatalogSnapshot(1, SyntheticData.books(seedBooks));
        this.customers = List.copyOf(SyntheticData.customers(seedCustomers));
        Map<Long, Customer> map = new HashMap<>();
        for (Customer customer : customers) {
            map.put(customer.id(), customer);
        }
        this.customerById = Map.copyOf(map);
    }

    /** The current immutable snapshot. */
    public CatalogSnapshot snapshot() {
        return snapshot;
    }

    public Optional<Customer> customer(long id) {
        return Optional.ofNullable(customerById.get(id));
    }

    public List<Customer> customers() {
        return customers;
    }

    /**
     * Imports CSV text. Accepted rows are appended; the catalogue version increases only when at least one row
     * was accepted. Re-sending the same file is harmless because duplicate SKUs are rejected.
     *
     * @throws IllegalArgumentException for a bad header, an unterminated quote, too many rows, or a result that
     *                                  would exceed {@link #MAX_BOOKS}
     */
    public synchronized ImportReport importCsv(String csv) {
        CatalogSnapshot base = snapshot;
        CsvImporter.Outcome outcome = CsvImporter.parse(csv, base);
        if (outcome.accepted().isEmpty()) {
            return new ImportReport(0, outcome.rejected(), outcome.errors(), base.size());
        }
        if (base.size() + outcome.accepted().size() > MAX_BOOKS) {
            throw new IllegalArgumentException("catalogue limit of " + MAX_BOOKS + " books would be exceeded");
        }
        List<Book> all = new ArrayList<>(base.size() + outcome.accepted().size());
        all.addAll(base.books());
        all.addAll(outcome.accepted());
        CatalogSnapshot next = new CatalogSnapshot(base.version() + 1, all);
        snapshot = next;
        return new ImportReport(outcome.accepted().size(), outcome.rejected(), outcome.errors(), next.size());
    }
}
`````

## `src/main/java/com/senior/booknest/catalog/CsvImporter.java`

`````java
package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Parses and validates catalogue CSV text. A pure function of its inputs: it never mutates the catalogue;
 * {@link CatalogStore} applies the accepted books.
 *
 * <p>Expected header (exact): {@code sku,title,author,genre,year,priceMinor,ratingTenths}. Fields may be
 * double-quoted; a doubled quote inside a quoted field is a literal quote. A quote in the middle of an unquoted
 * field is kept as a literal character. A leading UTF-8 byte order mark (added by some spreadsheet exports) is
 * ignored. Numeric fields are trimmed before parsing. Blank lines are skipped.
 */
public final class CsvImporter {

    /** The only accepted header line. */
    public static final String HEADER = "sku,title,author,genre,year,priceMinor,ratingTenths";
    /** Maximum number of data rows in a single import. */
    public static final int MAX_ROWS = 50_000;
    private static final int MAX_ERRORS_REPORTED = 10;
    private static final Pattern SKU = Pattern.compile("[A-Za-z0-9-]{1,32}");

    /** Result of parsing: accepted books (ids assigned) plus rejection details. */
    public record Outcome(List<Book> accepted, int rejected, List<String> errors) {
    }

    private CsvImporter() {
    }

    /**
     * Parses CSV text against an existing catalogue.
     *
     * @param csv  full CSV text including the header
     * @param base the catalogue the rows will be appended to (used for id assignment and SKU checks)
     * @return accepted and rejected rows
     * @throws IllegalArgumentException when the header is wrong, a quote is unterminated or there are more than
     *                                  {@link #MAX_ROWS} data rows (tokenising stops as soon as the limit is passed)
     */
    public static Outcome parse(String csv, CatalogSnapshot base) {
        List<List<String>> records = records(csv, MAX_ROWS + 1);
        if (records.isEmpty() || !HEADER.equals(String.join(",", records.get(0)))) {
            throw new IllegalArgumentException("header must be exactly: " + HEADER);
        }
        List<Book> accepted = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seenInFile = new HashSet<>();
        int rejected = 0;
        long nextId = base.nextId();
        for (int row = 1; row < records.size(); row++) {
            List<String> fields = records.get(row);
            if (fields.size() == 1 && fields.get(0).isBlank()) {
                continue;
            }
            String problem = validate(fields);
            if (problem == null) {
                String sku = fields.get(0);
                if (base.containsSku(sku) || !seenInFile.add(sku)) {
                    problem = "duplicate sku " + sku;
                }
            }
            if (problem != null) {
                rejected++;
                if (errors.size() < MAX_ERRORS_REPORTED) {
                    errors.add("record " + row + ": " + problem);
                }
                continue;
            }
            accepted.add(new Book(
                    nextId++,
                    fields.get(0),
                    fields.get(1),
                    fields.get(2),
                    Genre.parse(fields.get(3)).orElseThrow(),
                    Integer.parseInt(fields.get(4).trim()),
                    Integer.parseInt(fields.get(5).trim()),
                    Integer.parseInt(fields.get(6).trim())));
        }
        return new Outcome(accepted, rejected, errors);
    }

    private static String validate(List<String> fields) {
        if (fields.size() != 7) {
            return "expected 7 fields but found " + fields.size();
        }
        if (!SKU.matcher(fields.get(0)).matches()) {
            return "sku must match [A-Za-z0-9-]{1,32}";
        }
        if (fields.get(1).isBlank() || fields.get(1).length() > 120) {
            return "title must be 1-120 characters";
        }
        if (fields.get(2).isBlank() || fields.get(2).length() > 120) {
            return "author must be 1-120 characters";
        }
        if (Genre.parse(fields.get(3)).isEmpty()) {
            return "unknown genre";
        }
        Integer year = parseInt(fields.get(4));
        if (year == null || year < 1450 || year > 2100) {
            return "year must be an integer 1450-2100";
        }
        Integer price = parseInt(fields.get(5));
        if (price == null || price < 0 || price > 1_000_000) {
            return "priceMinor must be an integer 0-1000000";
        }
        Integer rating = parseInt(fields.get(6));
        if (rating == null || rating < 10 || rating > 50) {
            return "ratingTenths must be an integer 10-50";
        }
        return null;
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Splits CSV text into records of fields, honouring double-quoted fields.
     *
     * @throws IllegalArgumentException if a quoted field is never closed
     */
    static List<List<String>> records(String csv) {
        return records(csv, Integer.MAX_VALUE);
    }

    /**
     * Same as {@link #records(String)} but aborts as soon as more than {@code maxRecords} records (the header
     * included) have been produced, so a hostile body cannot make the parser build millions of records first.
     *
     * @throws IllegalArgumentException if the record limit is exceeded or a quoted field is never closed
     */
    static List<List<String>> records(String csv, int maxRecords) {
        if (csv.startsWith("\uFEFF")) {
            csv = csv.substring(1);
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean anyContent = false;
        int length = csv.length();
        for (int i = 0; i < length; i++) {
            char c = csv.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < length && csv.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
                continue;
            }
            if (c == '"' && field.length() == 0) {
                inQuotes = true;
                anyContent = true;
            } else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
                anyContent = true;
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < length && csv.charAt(i + 1) == '\n') {
                    i++;
                }
                if (anyContent || field.length() > 0) {
                    fields.add(field.toString());
                    records.add(fields);
                    checkLimit(records, maxRecords);
                }
                fields = new ArrayList<>();
                field.setLength(0);
                anyContent = false;
            } else {
                field.append(c);
                anyContent = true;
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("unterminated quoted field");
        }
        if (anyContent || field.length() > 0) {
            fields.add(field.toString());
            records.add(fields);
            checkLimit(records, maxRecords);
        }
        return records;
    }

    private static void checkLimit(List<List<String>> records, int maxRecords) {
        if (records.size() > maxRecords) {
            throw new IllegalArgumentException("too many rows, maximum is " + MAX_ROWS);
        }
    }
}
`````

## `src/main/java/com/senior/booknest/catalog/Customer.java`

`````java
package com.senior.booknest.catalog;

/** A synthetic customer. The favourite genre drives the recommendation score. */
public record Customer(long id, String name, Genre favoriteGenre) {
}
`````

## `src/main/java/com/senior/booknest/catalog/Genre.java`

`````java
package com.senior.booknest.catalog;

import java.util.Locale;
import java.util.Optional;

/** Book genres of the synthetic catalogue. */
public enum Genre {
    FICTION,
    SCIENCE,
    HISTORY,
    TECHNOLOGY,
    FANTASY,
    MYSTERY,
    BIOGRAPHY,
    COOKING;

    /** Case-insensitive parse; surrounding whitespace is ignored; unknown or null gives empty. */
    public static Optional<Genre> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String normalised = text.trim().toUpperCase(Locale.ROOT);
        for (Genre genre : values()) {
            if (genre.name().equals(normalised)) {
                return Optional.of(genre);
            }
        }
        return Optional.empty();
    }
}
`````

## `src/main/java/com/senior/booknest/catalog/ImportReport.java`

`````java
package com.senior.booknest.catalog;

import java.util.List;

/**
 * Result of a catalogue import.
 *
 * @param accepted   rows added to the catalogue
 * @param rejected   rows refused (validation failure or duplicate SKU)
 * @param errors     at most the first ten rejection messages
 * @param totalBooks catalogue size after the import
 */
public record ImportReport(int accepted, int rejected, List<String> errors, int totalBooks) {
}
`````

## `src/main/java/com/senior/booknest/catalog/SyntheticData.java`

`````java
package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Deterministic synthetic fixture generator. No randomness: every field is a pure function of the book index, so
 * two runs (and two machines) produce byte-identical data. All names are invented.
 *
 * <p>Field ranges: year 1950-2024, priceMinor 799-4998, ratingTenths 20-50, sku {@code BN-000001} onward,
 * ids dense from 1. One title template in four contains both "of" and "the", so multi-word queries such as
 * {@code of the} have matches.
 */
public final class SyntheticData {

    private static final String[] ADJECTIVES = {
        "Silent", "Golden", "Hidden", "Crimson", "Quiet", "Broken",
        "Endless", "Distant", "Gentle", "Burning", "Hollow", "Bright"
    };
    private static final String[] NOUNS = {
        "Garden", "River", "Lantern", "Compass", "Harbor", "Orchard", "Mirror", "Atlas",
        "Engine", "Bridge", "Forest", "Library", "Island", "Signal", "Ledger"
    };
    private static final String[] PLACES = {
        "Winter", "Lowlands", "North", "Valley", "Spring", "Midnight", "Coast"
    };
    private static final String[] FIRST_NAMES = {
        "Ada", "Boris", "Chen", "Dara", "Elio", "Farah", "Gus", "Hana", "Ivo", "Jade"
    };
    private static final String[] LAST_NAMES = {
        "Archer", "Bellamy", "Castillo", "Dunmore", "Eastwood", "Fairchild", "Granger", "Hartley", "Ibarra", "Jensen"
    };

    private SyntheticData() {
    }

    /** The first {@code count} books of the fixture. */
    public static List<Book> books(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative");
        }
        List<Book> books = new ArrayList<>(count);
        Genre[] genres = Genre.values();
        for (int i = 0; i < count; i++) {
            books.add(new Book(
                    i + 1L,
                    String.format(Locale.ROOT, "BN-%06d", i + 1),
                    title(i),
                    FIRST_NAMES[i % FIRST_NAMES.length] + " " + LAST_NAMES[(i / FIRST_NAMES.length) % LAST_NAMES.length],
                    genres[i % genres.length],
                    1950 + (i * 7) % 75,
                    799 + (i * 131) % 4200,
                    20 + (i * 13) % 31));
        }
        return books;
    }

    /** The first {@code count} customers of the fixture. */
    public static List<Customer> customers(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative");
        }
        List<Customer> customers = new ArrayList<>(count);
        Genre[] genres = Genre.values();
        for (int i = 0; i < count; i++) {
            customers.add(new Customer(
                    i + 1L,
                    FIRST_NAMES[i % FIRST_NAMES.length] + " " + LAST_NAMES[(i / FIRST_NAMES.length) % LAST_NAMES.length],
                    genres[(i * 3) % genres.length]));
        }
        return customers;
    }

    private static String title(int i) {
        String adjective = ADJECTIVES[i % ADJECTIVES.length];
        String noun = NOUNS[(i / ADJECTIVES.length) % NOUNS.length];
        String place = PLACES[(i / (ADJECTIVES.length * NOUNS.length)) % PLACES.length];
        String otherNoun = NOUNS[(i * 7 + 3) % NOUNS.length];
        return switch ((i / 7) % 4) {
            case 0 -> "The " + adjective + " " + noun;
            case 1 -> noun + " of the " + place;
            case 2 -> "A " + adjective + " " + noun + " in " + place;
            default -> adjective + " " + noun + " and the " + otherNoun;
        };
    }
}
`````

## `src/main/java/com/senior/booknest/catalog/Tokens.java`

`````java
package com.senior.booknest.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The single tokenizer shared by the linear search, the inverted index and the query parser. Using one
 * implementation is what guarantees that both search engines return identical results.
 *
 * <p>A token is a maximal run of ASCII letters and digits, lower-cased. Every other character (including
 * non-ASCII letters) is a separator; the synthetic data is ASCII only.
 */
public final class Tokens {

    private Tokens() {
    }

    /** Tokens of the text in order of appearance, duplicates kept. Null or empty text gives an empty list. */
    public static List<String> of(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        int length = text.length();
        int start = -1;
        for (int i = 0; i <= length; i++) {
            boolean word = i < length && isWordChar(text.charAt(i));
            if (word) {
                if (start < 0) {
                    start = i;
                }
            } else if (start >= 0) {
                tokens.add(text.substring(start, i).toLowerCase(Locale.ROOT));
                start = -1;
            }
        }
        return tokens;
    }

    /** The searchable text of a book: its title and its author. */
    public static String textOf(Book book) {
        return book.title() + " " + book.author();
    }

    private static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }
}
`````

## `src/main/java/com/senior/booknest/lab/Cli.java`

`````java
package com.senior.booknest.lab;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Tiny strict argument parser for the lab command-line tools: {@code --key value} options and bare
 * {@code --flag} switches. Unknown options, missing values and out-of-range numbers fail with a clear message.
 */
final class Cli {

    private final Map<String, String> values = new HashMap<>();
    private final Set<String> flags = new HashSet<>();

    private Cli() {
    }

    static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys) {
        Cli cli = new Cli();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("unexpected argument: " + arg);
            }
            String key = arg.substring(2);
            if (flagKeys.contains(key)) {
                cli.flags.add(key);
            } else if (valueKeys.contains(key)) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException("--" + key + " needs a value");
                }
                cli.values.put(key, args[++i]);
            } else {
                throw new IllegalArgumentException("unknown option: --" + key);
            }
        }
        return cli;
    }

    String string(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    int integer(String key, int defaultValue, int min, int max) {
        String text = values.get(key);
        if (text == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be an integer, was: " + text);
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException("--" + key + " must be " + min + ".." + max + ", was " + value);
        }
        return value;
    }

    boolean flag(String key) {
        return flags.contains(key);
    }
}
`````

## `src/main/java/com/senior/booknest/lab/GcWorkload.java`

`````java
package com.senior.booknest.lab;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Standalone allocation workload for comparing garbage collectors on a bounded heap (scenario S01-03).
 *
 * <p>It builds a live set of {@code --live-mb} MiB (64 KiB blocks), then {@code --threads} workers allocate
 * short-lived 16 KiB blocks for {@code --seconds}; roughly one operation in 1,000 replaces a block of the live
 * set so objects are promoted and old blocks die (a realistic generational pattern). Each operation's wall time is
 * recorded in a power-of-two microsecond histogram; the maximum and an approximate p99 show pause-induced stalls.
 *
 * <p>Output is key=value lines. {@code gc_pause_*} sums only collector beans that report stop-the-world work
 * (beans whose name contains "Cycles" or "Concurrent" are excluded, because their time overlaps with the
 * application and is not comparable between collectors). Bean names differ between collectors and JDK builds,
 * so every name is printed in {@code gc_beans}; the GC log (-Xlog:gc*) is the authoritative record.
 *
 * <p>Run with a bounded heap, for example
 * {@code java -Xms512m -Xmx512m -XX:+UseG1GC -cp target/classes com.senior.booknest.lab.GcWorkload --seconds 20}.
 */
public final class GcWorkload {

    private static final int BLOCK_BYTES = 64 * 1024;
    private static final int TEMP_BYTES = 16 * 1024;
    private static final int BUCKETS = 40;

    private GcWorkload() {
    }

    public static void main(String[] args) throws InterruptedException {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("seconds", "live-mb", "threads"), Set.of());
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: GcWorkload [--seconds 1..600] [--live-mb 0..2048] [--threads 1..8]");
            System.exit(2);
            return;
        }
        int seconds = cli.integer("seconds", 20, 1, 600);
        int liveMb = cli.integer("live-mb", 128, 0, 2048);
        int threads = cli.integer("threads", 2, 1, 8);
        long maxHeapMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        if (liveMb > maxHeapMb * 8 / 10) {
            System.err.println("error: --live-mb " + liveMb + " is more than 80% of the max heap (" + maxHeapMb
                    + " MiB); lower it or raise -Xmx");
            System.exit(2);
            return;
        }

        int blocks = (int) ((long) liveMb * 1024 * 1024 / BLOCK_BYTES);
        List<byte[]> live = new ArrayList<>(blocks);
        for (int i = 0; i < blocks; i++) {
            live.add(new byte[BLOCK_BYTES]);
        }
        final Object[] liveArray = live.toArray();
        live = null; // the array is now the only owner of the live set, so replaced blocks really die

        AtomicLong ops = new AtomicLong();
        AtomicLong sink = new AtomicLong();
        long[][] histograms = new long[threads][BUCKETS];
        long deadline = System.nanoTime() + seconds * 1_000_000_000L;
        Thread[] workers = new Thread[threads];
        long startNanos = System.nanoTime();
        for (int t = 0; t < threads; t++) {
            final long[] histogram = histograms[t];
            workers[t] = new Thread(() -> {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                long localOps = 0;
                long localSink = 0;
                while (System.nanoTime() < deadline) {
                    long begin = System.nanoTime();
                    byte[] temp = new byte[TEMP_BYTES];
                    temp[0] = (byte) localOps;
                    temp[TEMP_BYTES - 1] = (byte) (localOps >> 8);
                    localSink += temp[0] + temp[TEMP_BYTES - 1];
                    if (blocks > 0 && random.nextInt(1000) == 0) {
                        synchronized (liveArray) {
                            liveArray[random.nextInt(blocks)] = new byte[BLOCK_BYTES];
                        }
                    }
                    long micros = Math.max(1, (System.nanoTime() - begin) / 1000);
                    histogram[Math.min(BUCKETS - 1, 63 - Long.numberOfLeadingZeros(micros))]++;
                    localOps++;
                }
                ops.addAndGet(localOps);
                sink.addAndGet(localSink);
            }, "gc-workload-" + t);
            workers[t].start();
        }
        for (Thread worker : workers) {
            worker.join();
        }
        double elapsedSeconds = (System.nanoTime() - startNanos) / 1e9;

        long[] merged = new long[BUCKETS];
        long total = 0;
        int highest = 0;
        for (long[] histogram : histograms) {
            for (int b = 0; b < BUCKETS; b++) {
                merged[b] += histogram[b];
                total += histogram[b];
                if (histogram[b] > 0) {
                    highest = Math.max(highest, b);
                }
            }
        }
        long cumulative = 0;
        int p99Bucket = 0;
        for (int b = 0; b < BUCKETS; b++) {
            cumulative += merged[b];
            if (cumulative >= Math.ceil(total * 0.99)) {
                p99Bucket = b;
                break;
            }
        }

        List<String> names = new ArrayList<>();
        long pauseCount = 0;
        long pauseMillis = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            names.add(bean.getName());
            if (!bean.getName().contains("Cycles") && !bean.getName().contains("Concurrent")) {
                pauseCount += Math.max(0, bean.getCollectionCount());
                pauseMillis += Math.max(0, bean.getCollectionTime());
            }
        }
        System.out.println("seconds=" + seconds + " live_mb=" + liveMb + " threads=" + threads + " max_heap_mb=" + maxHeapMb);
        System.out.println("gc_beans=" + String.join("|", names));
        System.out.println("ops=" + ops.get());
        System.out.printf(Locale.ROOT, "ops_per_sec=%.0f%n", ops.get() / elapsedSeconds);
        System.out.println("op_latency_p99_upper_bound_us=" + (1L << (p99Bucket + 1)));
        System.out.println("op_latency_max_upper_bound_us=" + (1L << (highest + 1)));
        System.out.println("gc_pause_count=" + pauseCount);
        System.out.println("gc_pause_total_ms=" + pauseMillis);
        System.out.println("checksum=" + sink.get());
    }
}
`````

## `src/main/java/com/senior/booknest/lab/HotspotMath.java`

`````java
package com.senior.booknest.lab;

/** Deliberately CPU-bound arithmetic for the profiling lab. */
public final class HotspotMath {

    private HotspotMath() {
    }

    /** Naive exponential-time Fibonacci. The call tree is the hotspot a CPU profile shows. Caller bounds n. */
    public static long fib(int n) {
        return n < 2 ? n : fib(n - 1) + fib(n - 2);
    }
}
`````

## `src/main/java/com/senior/booknest/lab/LabController.java`

`````java
package com.senior.booknest.lab;

import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.api.ApiException;

/**
 * LAB-ONLY endpoints. The bean exists only when {@code booknest.lab.enabled=true}; otherwise these paths answer
 * 404. Every endpoint is capped so one request cannot exhaust the JVM, and the server is bound to 127.0.0.1.
 */
@RestController
@ConditionalOnProperty(name = "booknest.lab.enabled", havingValue = "true")
public class LabController {

    private static final Object LOCK = new Object();
    private static volatile long sink;

    /**
     * Allocates {@code count} short-lived arrays of {@code kb} KiB each (allocation-pressure scenario).
     * Caps: kb 1..1024, count 1..10000, kb x count at most 65536 KiB per call.
     */
    @GetMapping("/lab/allocate")
    public Map<String, Object> allocate(
            @RequestParam(name = "kb", defaultValue = "64") int kb,
            @RequestParam(name = "count", defaultValue = "100") int count) {
        if (kb < 1 || kb > 1024 || count < 1 || count > 10_000 || (long) kb * count > 65_536) {
            throw new ApiException(400, "invalid_parameter",
                    "kb must be 1..1024, count 1..10000 and kb x count at most 65536");
        }
        long checksum = 0;
        for (int i = 0; i < count; i++) {
            byte[] block = new byte[kb * 1024];
            block[0] = (byte) i;
            block[block.length - 1] = (byte) (i >> 8);
            checksum += block[0] + block[block.length - 1];
        }
        sink = checksum;
        return Map.of("allocatedKiB", (long) kb * count, "checksum", checksum);
    }

    /** Burns CPU with naive Fibonacci (CPU-hotspot scenario). n is capped at 40. */
    @GetMapping("/lab/cpu")
    public Map<String, Object> cpu(@RequestParam(name = "n", defaultValue = "30") int n) {
        if (n < 1 || n > 40) {
            throw new ApiException(400, "invalid_parameter", "n must be 1..40");
        }
        long value = HotspotMath.fib(n);
        sink = value;
        return Map.of("n", n, "fib", value);
    }

    /**
     * Holds one shared monitor for {@code holdMs} milliseconds (thread-dump scenario: concurrent callers show
     * as BLOCKED on the monitor). holdMs is capped at 200.
     */
    @GetMapping("/lab/contend")
    public Map<String, Object> contend(@RequestParam(name = "holdMs", defaultValue = "50") int holdMs) {
        if (holdMs < 0 || holdMs > 200) {
            throw new ApiException(400, "invalid_parameter", "holdMs must be 0..200");
        }
        synchronized (LOCK) {
            try {
                Thread.sleep(holdMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiException(503, "interrupted", "request interrupted");
            }
        }
        return Map.of("heldMs", holdMs);
    }
}
`````

## `src/main/java/com/senior/booknest/lab/LoadGenerator.java`

`````java
package com.senior.booknest.lab;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

/**
 * Small, bounded HTTP load generator that only targets loopback addresses (scenarios S01-01 .. S01-10).
 *
 * <p>Two arrival models, because they answer different questions (docs/11, docs/19):
 * <ul>
 *   <li><b>closed</b> ({@code --users N}): N virtual users each send the next request as soon as the previous one
 *       finishes. Offered load falls when the server slows down, so this model can hide overload
 *       ("coordinated omission" by construction).</li>
 *   <li><b>open</b> ({@code --mode open --rate R}): requests are scheduled at R per second whatever the server
 *       does. Each latency is measured from the INTENDED send time, so queueing delay inside the generator is
 *       counted, not hidden. When more than {@code --max-inflight} requests are still outstanding, further
 *       arrivals are DROPPED and counted as errors (the generator refuses to build an unbounded backlog).</li>
 * </ul>
 *
 * <p>{@code --requests N} (closed mode only) stops after N requests have been SENT; warm-up requests count
 * towards N, which is why the warm-up defaults to 0 in that mode; {@code --duration} remains a safety cap.
 * URL placeholders: {@code {n}} is the request sequence number, {@code {c}} a customer id 1..100.
 *
 * <p>Output is key=value lines. {@code sent} counts every request including warm-up; every other count (statuses, errors, timeouts,
 * percentiles) covers the measured window only. Percentiles cover COMPLETED requests only; when {@code dropped > 0} or any
 * timeout or connection error occurred, the line {@code percentiles_optimistic=true} is printed because those
 * requests have no latency sample.
 * {@code generator_max_lag_ms} (open mode) is the worst delay between a request's intended time and the moment the
 * generator actually dispatched it: a large value means the generator, not the server, was the bottleneck.
 */
public final class LoadGenerator {

    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");

    private final HttpClient client;
    private final String urlTemplate;
    private final long timeoutMs;
    private final LatencyRecorder recorder = new LatencyRecorder();
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong timeouts = new AtomicLong();
    private final AtomicLong connectionErrors = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();
    private final Map<Integer, AtomicLong> statuses = new java.util.concurrent.ConcurrentHashMap<>();

    private LoadGenerator(String urlTemplate, long timeoutMs) {
        this.urlTemplate = urlTemplate;
        this.timeoutMs = timeoutMs;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(Math.min(timeoutMs, 5_000)))
                .build();
    }

    public static void main(String[] args) throws Exception {
        Cli cli;
        try {
            cli = Cli.parse(args,
                    Set.of("url", "mode", "users", "rate", "duration", "warmup", "requests", "timeout-ms",
                            "max-inflight"),
                    Set.of());
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
            return;
        }
        String url = cli.string("url", null);
        String mode = cli.string("mode", "closed");
        try {
            if (url == null) {
                throw new IllegalArgumentException("--url is required");
            }
            if (!mode.equals("closed") && !mode.equals("open")) {
                throw new IllegalArgumentException("--mode must be closed or open");
            }
            requireLoopback(url);
            int users = cli.integer("users", 4, 1, 64);
            int rate = cli.integer("rate", 50, 1, 2_000);
            int duration = cli.integer("duration", 10, 1, 300);
            boolean byRequests = cli.string("requests", null) != null;
            int requests = cli.integer("requests", 0, 1, 1_000_000);
            if (byRequests && mode.equals("open")) {
                throw new IllegalArgumentException("--requests is supported in closed mode only");
            }
            int warmup = cli.integer("warmup", byRequests ? 0 : 2, 0, 60);
            long timeoutMs = cli.integer("timeout-ms", 5_000, 100, 60_000);
            int maxInflight = cli.integer("max-inflight", 256, 1, 1_024);

            LoadGenerator generator = new LoadGenerator(url, timeoutMs);
            long t0 = System.nanoTime();
            long measureStart = t0 + warmup * 1_000_000_000L;
            long deadline = t0 + (warmup + duration) * 1_000_000_000L;
            long end;
            double maxLagMs = 0;
            if (mode.equals("closed")) {
                generator.runClosed(users, byRequests ? requests : -1, measureStart, deadline);
                end = System.nanoTime();
            } else {
                maxLagMs = generator.runOpen(rate, maxInflight, t0, measureStart, deadline);
                end = System.nanoTime();
            }
            generator.report(mode, mode.equals("closed") ? users : rate, warmup, Math.max(1, end - measureStart), maxLagMs);
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
        }
    }

    private static void usage(String message) {
        System.err.println("error: " + message);
        System.err.println("usage: LoadGenerator --url URL [--mode closed|open] [--users 1..64] [--rate 1..2000]");
        System.err.println("       [--duration 1..300] [--warmup 0..60] [--requests 1..1000000 (closed only)]");
        System.err.println("       [--timeout-ms 100..60000] [--max-inflight 1..1024]   target must be 127.0.0.1, localhost or [::1]");
        System.exit(2);
    }

    /** Refuses any target that is not loopback, whatever the placeholders expand to. */
    static void requireLoopback(String urlTemplate) {
        URI uri;
        try {
            uri = URI.create(expand(urlTemplate, 0));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("--url is not a valid URL: " + e.getMessage());
        }
        if (!"http".equals(uri.getScheme())) {
            throw new IllegalArgumentException("--url must use http (loopback targets only)");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("--url must not contain credentials");
        }
        if (uri.getHost() == null || !LOOPBACK_HOSTS.contains(uri.getHost())) {
            throw new IllegalArgumentException("refusing non-loopback target: " + uri.getHost());
        }
    }

    static String expand(String template, long n) {
        return template.replace("{n}", Long.toString(n)).replace("{c}", Long.toString(1 + (n % 100)));
    }

    // -------------------------------------------------------------------------------------------- closed model

    private void runClosed(int users, int requestLimit, long measureStart, long deadline) throws InterruptedException {
        AtomicLong sequence = new AtomicLong();
        Thread[] threads = new Thread[users];
        for (int i = 0; i < users; i++) {
            threads[i] = new Thread(() -> {
                while (System.nanoTime() < deadline) {
                    long n = sequence.getAndIncrement();
                    if (requestLimit >= 0 && n >= requestLimit) {
                        return;
                    }
                    long begin = System.nanoTime();
                    if (!execute(n, begin, begin >= measureStart)) {
                        return;
                    }
                }
            }, "load-user-" + i);
            threads[i].start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    // ---------------------------------------------------------------------------------------------- open model

    private double runOpen(int rate, int maxInflight, long t0, long measureStart, long deadline)
            throws InterruptedException {
        Semaphore inflight = new Semaphore(maxInflight);
        long intervalNanos = 1_000_000_000L / rate;
        long maxLagNanos = 0;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            long n = 0;
            while (true) {
                long intended = t0 + n * intervalNanos;
                if (intended >= deadline) {
                    break;
                }
                long wait = intended - System.nanoTime();
                if (wait > 0) {
                    LockSupport.parkNanos(wait);
                    continue;
                }
                maxLagNanos = Math.max(maxLagNanos, -wait);
                final long sequence = n++;
                if (!inflight.tryAcquire()) {
                    dropped.incrementAndGet();
                    continue;
                }
                final boolean measured = intended >= measureStart;
                executor.execute(() -> {
                    try {
                        execute(sequence, intended, measured);
                    } finally {
                        inflight.release();
                    }
                });
            }
            executor.shutdown();
            executor.awaitTermination(timeoutMs + 5_000, TimeUnit.MILLISECONDS);
        }
        return maxLagNanos / 1e6;
    }

    // ------------------------------------------------------------------------------------------ one request

    /**
     * Sends one request and records the outcome. Latency runs from {@code startNanos} to completion (in the open
     * model startNanos is the intended send time). Returns false when the thread was interrupted.
     */
    private boolean execute(long n, long startNanos, boolean measured) {
        sent.incrementAndGet();
        HttpRequest request = HttpRequest.newBuilder(URI.create(expand(urlTemplate, n)))
                .timeout(Duration.ofMillis(timeoutMs))
                .GET()
                .build();
        int status;
        try {
            status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (HttpTimeoutException e) {
            if (measured) {
                timeouts.incrementAndGet();
                statuses.computeIfAbsent(-2, key -> new AtomicLong()).incrementAndGet();
            }
            return true;
        } catch (IOException e) {
            if (measured) {
                connectionErrors.incrementAndGet();
                statuses.computeIfAbsent(-1, key -> new AtomicLong()).incrementAndGet();
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        long latency = System.nanoTime() - startNanos;
        if (measured) {
            statuses.computeIfAbsent(status, key -> new AtomicLong()).incrementAndGet();
            recorder.add(latency);
        }
        return true;
    }

    // -------------------------------------------------------------------------------------------------- report

    private void report(String mode, int level, int warmup, long measuredNanos, double maxLagMs) {
        long[] latencies = recorder.sortedCopy();
        long completedOk = 0;
        long nonSuccess = 0;
        for (Map.Entry<Integer, AtomicLong> entry : new TreeMap<>(statuses).entrySet()) {
            if (entry.getKey() >= 200 && entry.getKey() < 300) {
                completedOk += entry.getValue().get();
            } else {
                nonSuccess += entry.getValue().get();
            }
        }
        long errors = nonSuccess + dropped.get();
        double seconds = measuredNanos / 1e9;
        System.out.println("mode=" + mode + (mode.equals("closed") ? " users=" : " rate_per_sec=") + level
                + " warmup_s=" + warmup);
        System.out.println("sent=" + sent.get());
        System.out.println("measured_completed=" + latencies.length);
        System.out.println("success_2xx=" + completedOk);
        System.out.println("errors=" + errors);
        System.out.println("dropped=" + dropped.get());
        System.out.println("timeouts=" + timeouts.get());
        System.out.println("connection_errors=" + connectionErrors.get());
        System.out.printf(Locale.ROOT, "measured_seconds=%.2f%n", seconds);
        System.out.printf(Locale.ROOT, "throughput_rps=%.1f%n", latencies.length / seconds);
        System.out.printf(Locale.ROOT, "p50_ms=%.3f%n", percentile(latencies, 50));
        System.out.printf(Locale.ROOT, "p95_ms=%.3f%n", percentile(latencies, 95));
        System.out.printf(Locale.ROOT, "p99_ms=%.3f%n", percentile(latencies, 99));
        System.out.printf(Locale.ROOT, "max_ms=%.3f%n", latencies.length == 0 ? 0.0 : latencies[latencies.length - 1] / 1e6);
        System.out.printf(Locale.ROOT, "generator_max_lag_ms=%.3f%n", maxLagMs);
        if (dropped.get() > 0 || timeouts.get() + connectionErrors.get() > 0) {
            System.out.println("percentiles_optimistic=true");
        }
        for (Map.Entry<Integer, AtomicLong> entry : new TreeMap<>(statuses).entrySet()) {
            String name = entry.getKey() == -1 ? "status_connection_error"
                    : entry.getKey() == -2 ? "status_timeout" : "status_" + entry.getKey();
            System.out.println(name + "=" + entry.getValue().get());
        }
    }

    private static double percentile(long[] sortedNanos, double p) {
        if (sortedNanos.length == 0) {
            return 0.0;
        }
        int index = (int) Math.ceil(p / 100.0 * sortedNanos.length) - 1;
        return sortedNanos[Math.max(0, Math.min(sortedNanos.length - 1, index))] / 1e6;
    }

    /** Append-only, thread-safe growable array of latency samples (bounded by the run length). */
    private static final class LatencyRecorder {
        private long[] data = new long[1 << 12];
        private int size;

        synchronized void add(long nanos) {
            if (size == data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = nanos;
        }

        synchronized long[] sortedCopy() {
            long[] copy = Arrays.copyOf(data, size);
            Arrays.sort(copy);
            return copy;
        }
    }
}
`````

## `src/main/java/com/senior/booknest/lab/LookupBenchmark.java`

`````java
package com.senior.booknest.lab;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.SyntheticData;

/**
 * ArrayList vs HashMap lookup comparison (hand-written timing harness, deliberately not JMH: see ADR-009).
 *
 * <p>Three access patterns are timed on the same synthetic books:
 * <ul>
 *   <li>{@code arraylist_scan}: find a book by SKU with a linear scan of an ArrayList, O(N);</li>
 *   <li>{@code hashmap_get}: find a book by SKU in a HashMap, expected O(1);</li>
 *   <li>{@code arraylist_index}: fetch a book by position from an ArrayList, O(1) (the pattern where an
 *       ArrayList is the right structure).</li>
 * </ul>
 * One warm-up round is discarded, then {@code --rounds} measured rounds are reported as nanoseconds per lookup.
 * The numbers are INDICATIVE only: a hand-written harness cannot rule out every JIT and cache effect, which is
 * exactly what docs/18 explains. The printed checksum prevents dead-code elimination.
 *
 * <p>Usage: {@code java -cp target/classes com.senior.booknest.lab.LookupBenchmark --size 10000 --lookups 2000}
 */
public final class LookupBenchmark {

    private LookupBenchmark() {
    }

    public static void main(String[] args) {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("size", "lookups", "rounds"), Set.of());
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: LookupBenchmark [--size 100..2000000] [--lookups 1..1000000] [--rounds 1..20]");
            System.exit(2);
            return;
        }
        int size = cli.integer("size", 10_000, 100, 2_000_000);
        int lookups = cli.integer("lookups", 2_000, 1, 1_000_000);
        int rounds = cli.integer("rounds", 5, 1, 20);

        List<Book> list = new ArrayList<>(SyntheticData.books(size));
        Map<String, Book> map = new HashMap<>(size * 2);
        for (Book book : list) {
            map.put(book.sku(), book);
        }
        String[] keys = new String[lookups];
        int[] positions = new int[lookups];
        for (int i = 0; i < lookups; i++) {
            positions[i] = (int) (((long) i * 7919L) % size);
            keys[i] = list.get(positions[i]).sku();
        }

        long checksum = 0;
        long[] scan = new long[rounds];
        long[] hash = new long[rounds];
        long[] index = new long[rounds];
        for (int round = -1; round < rounds; round++) {
            long t0 = System.nanoTime();
            long a = 0;
            for (String key : keys) {
                for (Book book : list) {
                    if (book.sku().equals(key)) {
                        a += book.id();
                        break;
                    }
                }
            }
            long t1 = System.nanoTime();
            long b = 0;
            for (String key : keys) {
                b += map.get(key).id();
            }
            long t2 = System.nanoTime();
            long c = 0;
            for (int position : positions) {
                c += list.get(position).id();
            }
            long t3 = System.nanoTime();
            checksum += a + b + c;
            if (round >= 0) {
                scan[round] = (t1 - t0) / lookups;
                hash[round] = (t2 - t1) / lookups;
                index[round] = (t3 - t2) / lookups;
            }
        }
        System.out.println("size=" + size + " lookups=" + lookups + " rounds=" + rounds);
        report("arraylist_scan", scan);
        report("hashmap_get", hash);
        report("arraylist_index", index);
        System.out.println("checksum=" + checksum);
        System.out.println("note=indicative only; hand-written harness, not JMH");
    }

    private static void report(String name, long[] nanosPerLookup) {
        long min = Long.MAX_VALUE;
        long max = 0;
        long sum = 0;
        for (long value : nanosPerLookup) {
            min = Math.min(min, value);
            max = Math.max(max, value);
            sum += value;
        }
        System.out.println(name + "_ns_per_lookup_min=" + min);
        System.out.println(name + "_ns_per_lookup_mean=" + (sum / nanosPerLookup.length));
        System.out.println(name + "_ns_per_lookup_max=" + max);
    }
}
`````

## `src/main/java/com/senior/booknest/lab/OomDrill.java`

`````java
package com.senior.booknest.lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Controlled OutOfMemoryError drill for a DISPOSABLE JVM (scenario S01-08). Run it only with a small explicit
 * heap, for example {@code java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill ...}.
 *
 * <p>Default mode retains 256 KiB blocks until the JVM throws OutOfMemoryError, catches it, releases everything
 * and reports. The block size is deliberately below half of the smallest G1 region (1 MiB), so the blocks are
 * ordinary objects, not "humongous" allocations that each occupy whole regions and make the retained total depend
 * on region layout. {@code --guard} demonstrates the fix: a memory budget (a quarter of the max heap) is checked
 * before each allocation, so the program stops cleanly and never throws. {@code --limit-mib} is a safety stop
 * (default 4096) so that a mistakenly large -Xmx cannot make the drill consume the host: the drill prints
 * {@code safety_cap_reached=true} and stops before exhausting memory.
 */
public final class OomDrill {

    private static final int MIB = 1024 * 1024;
    private static final int BLOCK_BYTES = 256 * 1024;
    private static final int BLOCKS_PER_MIB = MIB / BLOCK_BYTES;

    private OomDrill() {
    }

    public static void main(String[] args) {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("limit-mib"), Set.of("guard"));
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: OomDrill [--guard] [--limit-mib 1..8192]");
            System.exit(2);
            return;
        }
        int limitBlocks = cli.integer("limit-mib", 4096, 1, 8192) * BLOCKS_PER_MIB;
        long maxHeapMib = Runtime.getRuntime().maxMemory() / MIB;
        System.out.println("max_heap_mib=" + maxHeapMib);
        List<byte[]> held = new ArrayList<>();
        if (cli.flag("guard")) {
            long budgetBlocks = Math.min(limitBlocks, maxHeapMib / 4 * BLOCKS_PER_MIB);
            int retained = 0;
            while (retained < budgetBlocks) {
                held.add(new byte[BLOCK_BYTES]);
                retained++;
            }
            System.out.println("guard_budget_mib=" + (budgetBlocks / BLOCKS_PER_MIB));
            System.out.println("guard_stopped=true");
            System.out.println("retained_mib=" + (retained / BLOCKS_PER_MIB));
            System.out.println("oom_caught=false");
            return;
        }
        int retained = 0;
        try {
            while (retained < limitBlocks) {
                held.add(new byte[BLOCK_BYTES]);
                retained++;
            }
            held.clear();
            System.out.println("safety_cap_reached=true");
            System.out.println("retained_mib=" + (retained / BLOCKS_PER_MIB));
            System.out.println("oom_caught=false");
        } catch (OutOfMemoryError e) {
            held.clear();
            held = null;
            System.out.println("oom_caught=true");
            System.out.println("retained_mib=" + (retained / BLOCKS_PER_MIB));
            System.out.println("jvm_alive_after_oom=true");
        }
    }
}
`````

## `src/main/java/com/senior/booknest/lab/SeedCsv.java`

`````java
package com.senior.booknest.lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CsvImporter;
import com.senior.booknest.catalog.Customer;
import com.senior.booknest.catalog.SyntheticData;

/**
 * Writes the deterministic fixture as CSV files so the fixture can be inspected, diffed and re-imported.
 *
 * <p>Files written into {@code --out DIR}: {@code books.csv} (the first {@code --books} books, in the exact
 * format the admin import accepts), {@code customers.csv} (id,name,favoriteGenre) and, when {@code --extra N}
 * is given, {@code extra-books.csv} with N NEW books (SKU prefix {@code NX-}) that import cleanly into the
 * default catalogue. Only these fixed file names are written, and only inside the output directory.
 *
 * <p>Usage: {@code java -cp target/classes com.senior.booknest.lab.SeedCsv --out .run/seed --extra 100}
 */
public final class SeedCsv {

    private SeedCsv() {
    }

    public static void main(String[] args) throws IOException {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("out", "books", "customers", "extra"), Set.of());
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: SeedCsv --out DIR [--books 0..200000] [--customers 0..10000] [--extra 0..50000]");
            System.exit(2);
            return;
        }
        String out = cli.string("out", null);
        if (out == null || out.isBlank()) {
            System.err.println("error: --out DIR is required");
            System.exit(2);
            return;
        }
        int books = cli.integer("books", 10_000, 0, 200_000);
        int customers = cli.integer("customers", 100, 0, 10_000);
        int extra = cli.integer("extra", 0, 0, CsvImporter.MAX_ROWS);
        Path dir = Path.of(out);
        Files.createDirectories(dir);

        StringBuilder booksCsv = new StringBuilder(CsvImporter.HEADER).append('\n');
        for (Book book : SyntheticData.books(books)) {
            booksCsv.append(row(book.sku(), book.title(), book.author(), book.genre().name(),
                    book.year(), book.priceMinor(), book.ratingTenths())).append('\n');
        }
        write(dir.resolve("books.csv"), booksCsv);

        StringBuilder customersCsv = new StringBuilder("id,name,favoriteGenre\n");
        for (Customer customer : SyntheticData.customers(customers)) {
            customersCsv.append(customer.id()).append(',').append(escape(customer.name())).append(',')
                    .append(customer.favoriteGenre().name()).append('\n');
        }
        write(dir.resolve("customers.csv"), customersCsv);

        if (extra > 0) {
            List<Book> template = SyntheticData.books(extra);
            StringBuilder extraCsv = new StringBuilder(CsvImporter.HEADER).append('\n');
            for (int i = 0; i < template.size(); i++) {
                Book book = template.get(i);
                extraCsv.append(row(String.format(Locale.ROOT, "NX-%05d", i + 1), "Imported " + book.title(), book.author(),
                        book.genre().name(), book.year(), book.priceMinor(), book.ratingTenths())).append('\n');
            }
            write(dir.resolve("extra-books.csv"), extraCsv);
        }
        System.out.println("books=" + books + " customers=" + customers + " extra=" + extra + " dir=" + dir);
    }

    private static String row(String sku, String title, String author, String genre, int year, int price, int rating) {
        return escape(sku) + "," + escape(title) + "," + escape(author) + "," + genre + "," + year + "," + price + ","
                + rating;
    }

    private static String escape(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    private static void write(Path path, CharSequence content) throws IOException {
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }
}
`````

## `src/main/java/com/senior/booknest/recommend/Recommendation.java`

`````java
package com.senior.booknest.recommend;

import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * A recommendation response.
 *
 * @param customerId     the customer
 * @param catalogVersion catalogue version the list was computed against
 * @param cacheHit       true when served from the cache
 * @param items          recommended books, best first
 */
public record Recommendation(long customerId, long catalogVersion, boolean cacheHit, List<Book> items) {
}
`````

## `src/main/java/com/senior/booknest/recommend/RecommendationService.java`

`````java
package com.senior.booknest.recommend;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.senior.booknest.api.ApiException;
import com.senior.booknest.cache.CachedRecommendation;
import com.senior.booknest.cache.RecommendationCache;
import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.Customer;
import com.senior.booknest.catalog.Genre;

/**
 * Computes personalised recommendations and caches them.
 *
 * <p>Score (integers only): {@code ratingTenths * 10 + (genre == favourite ? 150 : 0) + max(0, year - 2000)}.
 * Ties are broken by lower id. The cache key is {@code version|customerId|limit|session}: including the catalogue
 * version makes a stale list impossible after an import, and including the caller-supplied {@code session} is the
 * deliberate trigger for the leak in the flawed baseline cache (many distinct sessions, many distinct keys).
 */
@Service
public class RecommendationService {

    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 50;

    private final CatalogStore store;
    private final RecommendationCache cache;
    private final int paddingBytes;

    public RecommendationService(
            CatalogStore store,
            RecommendationCache cache,
            @Value("${booknest.cache.padding-bytes:65536}") int paddingBytes) {
        if (paddingBytes < 0 || paddingBytes > 1_048_576) {
            throw new IllegalArgumentException("booknest.cache.padding-bytes must be 0..1048576");
        }
        this.store = store;
        this.cache = cache;
        this.paddingBytes = paddingBytes;
    }

    /**
     * @throws ApiException 404 when the customer does not exist
     */
    public Recommendation recommend(long customerId, int limit, String session) {
        CatalogSnapshot snapshot = store.snapshot();
        Customer customer = store.customer(customerId)
                .orElseThrow(() -> new ApiException(404, "customer_not_found", "no customer with id " + customerId));
        String key = snapshot.version() + "|" + customerId + "|" + limit + "|" + session;
        Optional<CachedRecommendation> hit = cache.get(key);
        if (hit.isPresent()) {
            CachedRecommendation cached = hit.get();
            return new Recommendation(customerId, cached.catalogVersion(), true, cached.books());
        }
        List<Book> top = topBooks(snapshot, customer.favoriteGenre(), limit);
        cache.put(key, new CachedRecommendation(snapshot.version(), top, new byte[paddingBytes]));
        return new Recommendation(customerId, snapshot.version(), false, top);
    }

    /** Integer score of a book for a customer who prefers {@code favourite}. */
    static int score(Book book, Genre favourite) {
        return book.ratingTenths() * 10 + (book.genre() == favourite ? 150 : 0) + Math.max(0, book.year() - 2000);
    }

    private record Scored(int score, Book book) {
    }

    /** Top {@code limit} books by score using a bounded min-heap: O(N log limit). */
    static List<Book> topBooks(CatalogSnapshot snapshot, Genre favourite, int limit) {
        // Head of the queue is the WORST kept candidate: lowest score, and for equal scores the highest id.
        Comparator<Scored> worstFirst = (a, b) -> {
            int byScore = Integer.compare(a.score(), b.score());
            return byScore != 0 ? byScore : Long.compare(b.book().id(), a.book().id());
        };
        PriorityQueue<Scored> heap = new PriorityQueue<>(limit + 1, worstFirst);
        for (Book book : snapshot.books()) {
            Scored candidate = new Scored(score(book, favourite), book);
            if (heap.size() < limit) {
                heap.add(candidate);
            } else if (worstFirst.compare(candidate, heap.peek()) > 0) {
                heap.poll();
                heap.add(candidate);
            }
        }
        List<Scored> kept = new ArrayList<>(heap);
        kept.sort(worstFirst.reversed());
        List<Book> result = new ArrayList<>(kept.size());
        for (Scored scored : kept) {
            result.add(scored.book());
        }
        return List.copyOf(result);
    }
}
`````

## `src/main/java/com/senior/booknest/search/BookSearch.java`

`````java
package com.senior.booknest.search;

import com.senior.booknest.catalog.CatalogSnapshot;

/** A search strategy over an immutable catalogue snapshot. All implementations must return identical results. */
public interface BookSearch {

    /** Short stable name used in responses and in the lab-only engine override. */
    String name();

    SearchResult search(CatalogSnapshot snapshot, SearchQuery query);
}
`````

## `src/main/java/com/senior/booknest/search/IndexedBookSearch.java`

`````java
package com.senior.booknest.search;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.Tokens;

/**
 * Inverted-index search. The snapshot already holds, for every token, the ascending positions of the books that
 * contain it; a query is answered by intersecting those sorted arrays, smallest first. Finding the matches costs
 * O(a + b) per intersection step over the posting lists involved, not O(catalogue size); heavily skewed lists
 * could use binary search or galloping instead. Ordering the m matches afterwards costs O(m log m) (shared
 * {@code SearchOrdering}), and an empty query matches every book, so it is a full scan plus a sort of the
 * whole catalogue.
 */
public final class IndexedBookSearch implements BookSearch {

    @Override
    public String name() {
        return "indexed";
    }

    @Override
    public SearchResult search(CatalogSnapshot snapshot, SearchQuery query) {
        Set<String> wanted = new LinkedHashSet<>(Tokens.of(query.text()));
        List<Book> books = snapshot.books();
        List<Book> matches = new ArrayList<>();
        if (wanted.isEmpty()) {
            for (Book book : books) {
                if (query.genre() == null || book.genre() == query.genre()) {
                    matches.add(book);
                }
            }
            return SearchOrdering.page(matches, query);
        }
        List<int[]> lists = new ArrayList<>(wanted.size());
        for (String token : wanted) {
            int[] postings = snapshot.postings(token);
            if (postings == null) {
                return new SearchResult(0, List.of());
            }
            lists.add(postings);
        }
        lists.sort(Comparator.comparingInt(array -> array.length));
        int[] result = lists.get(0);
        for (int i = 1; i < lists.size() && result.length > 0; i++) {
            result = intersect(result, lists.get(i));
        }
        for (int position : result) {
            Book book = books.get(position);
            if (query.genre() == null || book.genre() == query.genre()) {
                matches.add(book);
            }
        }
        return SearchOrdering.page(matches, query);
    }

    /** Intersection of two ascending int arrays using a two-pointer merge, O(a + b). */
    static int[] intersect(int[] a, int[] b) {
        int[] out = new int[Math.min(a.length, b.length)];
        int i = 0;
        int j = 0;
        int n = 0;
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                out[n++] = a[i];
                i++;
                j++;
            } else if (a[i] < b[j]) {
                i++;
            } else {
                j++;
            }
        }
        return Arrays.copyOf(out, n);
    }
}
`````

## `src/main/java/com/senior/booknest/search/LinearBookSearch.java`

`````java
package com.senior.booknest.search;

import java.util.ArrayList;
import java.util.List;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.CatalogSnapshot;
import com.senior.booknest.catalog.Tokens;

/**
 * FLAWED BASELINE (intentional CPU hotspot): scans every book and re-tokenises its title and author on every
 * query. Correct, but O(N x text length) per request, and it allocates a token list per book per query. The
 * indexed engine returns exactly the same results; the difference is cost. Used by scenario S01-04.
 */
public final class LinearBookSearch implements BookSearch {

    @Override
    public String name() {
        return "linear";
    }

    @Override
    public SearchResult search(CatalogSnapshot snapshot, SearchQuery query) {
        List<String> wanted = Tokens.of(query.text());
        List<Book> matches = new ArrayList<>();
        for (Book book : snapshot.books()) {
            if (query.genre() != null && book.genre() != query.genre()) {
                continue;
            }
            if (wanted.isEmpty() || Tokens.of(Tokens.textOf(book)).containsAll(wanted)) {
                matches.add(book);
            }
        }
        return SearchOrdering.page(matches, query);
    }
}
`````

## `src/main/java/com/senior/booknest/search/SearchEngines.java`

`````java
package com.senior.booknest.search;

import org.springframework.stereotype.Component;

/** The two search engines. Production traffic always uses {@link #indexed()}; the linear engine is lab-only. */
@Component
public class SearchEngines {

    private final BookSearch indexed = new IndexedBookSearch();
    private final BookSearch linear = new LinearBookSearch();

    public BookSearch indexed() {
        return indexed;
    }

    public BookSearch linear() {
        return linear;
    }

    /** The engine with this name, or null when unknown. */
    public BookSearch byName(String name) {
        return switch (name) {
            case "indexed" -> indexed;
            case "linear" -> linear;
            default -> null;
        };
    }
}
`````

## `src/main/java/com/senior/booknest/search/SearchOrdering.java`

`````java
package com.senior.booknest.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * The one ordering and paging rule shared by every engine: rating descending, then id ascending. Sharing it is
 * what makes "identical results" a property of the code rather than of luck.
 */
final class SearchOrdering {

    static final Comparator<Book> ORDER = (a, b) -> {
        int byRating = Integer.compare(b.ratingTenths(), a.ratingTenths());
        return byRating != 0 ? byRating : Long.compare(a.id(), b.id());
    };

    private SearchOrdering() {
    }

    /** Sorts the matches (O(m log m)) and returns the requested page together with the total match count. */
    static SearchResult page(List<Book> matches, SearchQuery query) {
        List<Book> sorted = new ArrayList<>(matches);
        sorted.sort(ORDER);
        int total = sorted.size();
        int from = Math.min(query.offset(), total);
        int to = Math.min(total, from + query.limit());
        return new SearchResult(total, List.copyOf(sorted.subList(from, to)));
    }
}
`````

## `src/main/java/com/senior/booknest/search/SearchQuery.java`

`````java
package com.senior.booknest.search;

import com.senior.booknest.catalog.Genre;

/**
 * A validated search request.
 *
 * @param text   free text; every token must match (empty matches every book)
 * @param genre  optional genre filter, null for any
 * @param limit  page size, 1..100
 * @param offset number of results to skip, 0..10,000
 */
public record SearchQuery(String text, Genre genre, int limit, int offset) {

    public static final int MAX_LIMIT = 100;
    public static final int MAX_OFFSET = 10_000;

    public SearchQuery {
        text = text == null ? "" : text;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be 1.." + MAX_LIMIT);
        }
        if (offset < 0 || offset > MAX_OFFSET) {
            throw new IllegalArgumentException("offset must be 0.." + MAX_OFFSET);
        }
    }
}
`````

## `src/main/java/com/senior/booknest/search/SearchResult.java`

`````java
package com.senior.booknest.search;

import java.util.List;

import com.senior.booknest.catalog.Book;

/**
 * One page of results.
 *
 * @param total number of books that matched before paging
 * @param items the requested page, in the shared order (rating descending, id ascending)
 */
public record SearchResult(int total, List<Book> items) {
}
`````

## `src/main/resources/application.properties`

`````properties
# BookNest (Week 01) - defaults are the secure ones. Every key can be overridden by an environment variable
# (relaxed binding, e.g. BOOKNEST_ADMIN_TOKEN) or by a --key=value program argument. See docs/07-CONFIGURATION.md.

spring.application.name=booknest

# Network: loopback only, fixed port (rule: 20000 + week*100 + 1).
server.address=127.0.0.1
server.port=20101

# Threads: platform threads by default; scripts/start.sh --vthreads sets spring.threads.virtual.enabled=true.
spring.threads.virtual.enabled=false
# Tomcat limits stated explicitly (these equal the framework defaults; written down so they can be tuned and observed).
server.tomcat.threads.max=200
server.tomcat.accept-count=100
server.tomcat.max-connections=8192

# Actuator: only health and metrics are exposed. env, heapdump, threaddump and the rest stay unexposed.
management.endpoints.web.exposure.include=health,metrics
management.endpoint.health.show-details=never

# Data: deterministic synthetic fixture (spec: 10,000 books, 100 customers).
booknest.seed.books=10000
booknest.seed.customers=100

# Recommendation cache: bounded (LRU) by default. "leaky" is a lab-only flawed baseline and refuses to start
# unless booknest.lab.enabled=true as well.
booknest.cache.mode=bounded
booknest.cache.max-entries=500
booknest.cache.padding-bytes=65536

# Admin: DISABLED (503) while the token is empty. scripts/start.sh generates a random token per run.
booknest.admin.token=

# Lab endpoints (/lab/*) and the ?engine= search override: OFF by default (404 / 400).
booknest.lab.enabled=false
`````

