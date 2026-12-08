# 06 - Code Walkthrough (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. This walkthrough was written by reading every file listed in section 1. Nothing was
compiled, started or measured; every statement about run-time behaviour is a reading of the code (PREDICTED), and every
statement about Spring Boot 4.0.0 internals is UNVERIFIED until the checks in [17-VERIFICATION.md](17-VERIFICATION.md) run on
the Mac. Numbers labelled ESTIMATE are derived from stated assumptions.

Full source text is not repeated here. The generated listing volumes contain every file verbatim, with line numbers:

| Volume | Content |
|---|---|
| [06a-SOURCE-LISTING-MAIN.md](06a-SOURCE-LISTING-MAIN.md) | `pom.xml`, `application.properties`, `env.example`, `.gitignore`, `.gitattributes` and every file under `src/main/java` |
| [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md) | every file under `src/test/java` |
| [06c-SOURCE-LISTING-SCRIPTS.md](06c-SOURCE-LISTING-SCRIPTS.md) | every file under `scripts/` and `scenarios/` including `fixtures/` |

Use this document to understand what the code does and why; use the volumes to read the exact text. After a review round the
code changed (see section 15, Status column); this document was reconciled with the CURRENT sources, including the per-file
line counts in section 1 and the explanations of `OomDrill`, `LoadGenerator`, `GcWorkload`, `AdminController` and the scripts. The
generated listing volumes 06a-06c may still show the pre-review text and line numbers: where they differ from the code, the code
wins. Line numbers are quoted only for `pom.xml` (section 3.1), which did not change; elsewhere they were removed rather than guessed.

Contents:

1. Complete tree
2. Dependencies and package structure
3. Build and configuration files
4. Main code, package `catalog`
5. Main code, packages `search`, `cache`, `recommend`
6. Main code, packages `api`, `admin`, `lab`
7. Annotation reference
8. Runtime call flows
9. Concurrency
10. Exception handling
11. Scripts
12. Scenarios
13. Tests
14. Design decisions
15. Review observations (defects and limitations found while reading)
16. Extension recipes and reading order

---

## 1. Complete tree

Line counts are of the generated files at the time of writing (a plain count of lines).

```
week-01/
  pom.xml                                   56
  env.example                               25
  .gitignore                                10
  .gitattributes                             8
  GENERATION_BRIEF.md                       (instructions for the documentation authors; not part of the product)
  src/main/resources/
    application.properties                  35
  src/main/java/com/senior/booknest/
    BookNestApplication.java                13
    catalog/
      Book.java                             16   record: one catalogue entry
      Customer.java                          5   record: synthetic customer
      Genre.java                            30   enum plus case-insensitive parse
      Tokens.java                           49   the single shared tokenizer
      SyntheticData.java                    87   deterministic fixture generator
      CatalogSnapshot.java                  91   immutable books, id map, SKU set, inverted index
      CatalogStore.java                     84   volatile snapshot holder, synchronized import
      CsvImporter.java                     204   CSV tokenizer and row validation
      ImportReport.java                     14   record: import result
    search/
      SearchQuery.java                      27   validated query record
      SearchResult.java                     14   page record
      BookSearch.java                       12   strategy interface
      SearchOrdering.java                   32   shared ordering and paging
      LinearBookSearch.java                 36   flawed baseline (CPU hotspot)
      IndexedBookSearch.java                83   inverted-index engine
      SearchEngines.java                    28   holder of the two engines
    cache/
      CachedRecommendation.java             13   record with padding ballast
      CacheStats.java                       14   record: statistics
      RecommendationCache.java              16   interface
      BoundedRecommendationCache.java       65   correct LRU implementation
      LeakyRecommendationCache.java         47   flawed unbounded baseline
      CacheConfig.java                      28   bean selection by property
    recommend/
      Recommendation.java                   16   record: response
      RecommendationService.java           102   scoring, top-k, cache use
    api/
      ApiException.java                     24   client-visible exception
      ApiError.java                         11   the single error body
      ApiExceptionHandler.java              43   exception to body mapping
      BookController.java                   90   GET /books, GET /books/{id}
      RecommendationController.java         42   GET /recommendations
      CacheStatsController.java             23   GET /cache/stats
    admin/
      AdminAuth.java                        35   token check
      AdminController.java                  88   POST /admin/import, POST /admin/cache/clear
    lab/
      HotspotMath.java                      13   naive Fibonacci
      LabController.java                    76   /lab/allocate, /lab/cpu, /lab/contend (lab mode only)
      Cli.java                              66   strict argument parser for the tools
      LoadGenerator.java                   324   closed and open load generator
      GcWorkload.java                      145   allocation workload for GC comparison
      OomDrill.java                         73   controlled OutOfMemoryError drill
      LookupBenchmark.java                 113   ArrayList vs HashMap timing harness
      SeedCsv.java                          95   fixture exporter
  src/test/java/com/senior/booknest/
    BookNestApiTest.java                   239   14 tests, full server, lab mode on
    SecureDefaultsApiTest.java             102    7 tests, full server, packaged defaults
    catalog/SyntheticDataTest.java          89    7 tests
    catalog/CsvImporterTest.java           204   15 tests
    search/SearchEquivalenceTest.java      143    8 tests
    cache/RecommendationCacheTest.java     154    8 tests
    recommend/RecommendationServiceTest.java 124   9 tests
  scripts/
    lib.sh                                 285   sourced helpers
    _mvn.sh                                 21   Maven or wrapper launcher
    start.sh                               129
    stop.sh                                 49
    health.sh                               22
    seed.sh                                 56
    test.sh                                 23
    run-scenario.sh                         61
    load.sh                                 18
    gc-compare.sh                           84
    lookup-bench.sh                         12
    oom-drill.sh                            63
    jfr-hotspots.sh                         78
    thread-dump.sh                          44
    reset.sh                                30
  scenarios/
    S01-01.sh                               77   leaky vs bounded cache
    S01-02.sh                               66   allocation pressure
    S01-03.sh                               40   G1 vs generational ZGC
    S01-04.sh                               66   CPU hotspot, JFR
    S01-05.sh                               63   thread dump, BLOCKED threads
    S01-06.sh                               56   JFR allocation analysis
    S01-07.sh                               69   search equivalence over HTTP
    S01-08.sh                               51   controlled OOM
    S01-09.sh                               44   ArrayList vs HashMap
    S01-10.sh                               69   CSV import
    fixtures/import-mixed.csv               12   10 data rows, 4 valid
  docs/                                          this documentation (22 documents plus adr/)
```

Totals (arithmetic on the table above, after the review round; excluding `GENERATION_BRIEF.md` and `docs/`): 41 main Java files
with 2,387 lines (application class 13, catalog 580 in 9 files, search 232 in 7, cache 183 in 6, recommend 118 in 2, api 233 in 6,
admin 123 in 2, lab 905 in 8); 7 test classes with 1,055 lines; 15 scripts with 975 lines; 10 scenario scripts with 601 lines
plus one 12-line fixture. These sums are not measurements of a built artefact.

Tests count: 7 + 15 + 8 + 8 + 9 + 14 + 7 = 68 `@Test` methods in 7 classes (recounted from the source files).

---

## 2. Dependencies and package structure

### 2.1 Build dependencies (from `pom.xml`)

| Dependency | Scope | Purpose |
|---|---|---|
| `spring-boot-starter-parent` 4.0.0 | parent | version management (pinned, UNVERIFIED: check C-01) |
| `spring-boot-starter-webmvc` | compile | Spring MVC and embedded Tomcat (artefact name per Boot 4 modularisation, UNVERIFIED) |
| `spring-boot-starter-actuator` | compile | `/actuator/health` and `/actuator/metrics` through Micrometer |
| `spring-boot-starter-test` | test | JUnit Jupiter, AssertJ, Spring test support |
| `spring-boot-maven-plugin` | build | repackages the executable jar `target/booknest.jar` (`finalName` is `booknest`) |

No JSON library is declared: Jackson arrives through the web starter. No database driver, no messaging library, no
logging dependency beyond what Boot brings. Java release 21 (`java.version`), source encoding UTF-8.

The lab tools (`LoadGenerator`, `GcWorkload`, `OomDrill`, `LookupBenchmark`, `SeedCsv`, `Cli`) live in the same module and the
same jar as the service. They use only the JDK (`java.net.http`, `java.lang.management`, `java.util.concurrent`) and, for
two of them, the domain classes `Book`, `Customer`, `SyntheticData` and `CsvImporter`. The scripts run them from
`target/classes` with `java -cp target/classes CLASS ARGS`, so they do not need the Spring libraries on the class path.

### 2.2 Package dependency graph (observed from imports)

```mermaid
flowchart LR
    subgraph WEB["Web edge"]
        API["api: controllers, error handling"]
        ADMIN["admin: token auth, import endpoint"]
        LAB["lab: LabController (lab mode only)"]
    end
    subgraph CORE["Core"]
        REC["recommend: scoring and cache use"]
        SEARCH["search: engines, ordering, paging"]
        CACHE["cache: bounded and leaky caches"]
        CAT["catalog: domain, snapshot, store, importer"]
    end
    subgraph TOOLS["Command-line tools (same module, no Spring)"]
        LG["LoadGenerator"]
        GW["GcWorkload"]
        OD["OomDrill"]
        LB["LookupBenchmark"]
        SC["SeedCsv"]
        CLI["Cli"]
    end
    API --> SEARCH
    API --> REC
    API --> CACHE
    API --> CAT
    ADMIN --> CAT
    ADMIN --> CACHE
    ADMIN --> API
    LAB --> API
    REC --> CACHE
    REC --> CAT
    REC --> API
    SEARCH --> CAT
    CACHE --> CAT
    LB --> CAT
    SC --> CAT
    LG --> CLI
    GW --> CLI
    OD --> CLI
    LB --> CLI
    SC --> CLI
```

Reading the graph:

- `catalog` depends on nothing in the project: it is the innermost package and can be tested without Spring (except for
  `CatalogStore`, which carries two `@Value` parameters but is also constructed directly by tests).
- `search` and `cache` depend only on `catalog`.
- `recommend` depends on `cache`, `catalog` and, for one class, on `api` (`ApiException`).
- `api` depends on `search`, `recommend`, `cache` and `catalog`. Together with the previous point this makes a package cycle
  `api <-> recommend` (the controller calls the service, the service throws an exception that lives in the controller
  package). It is harmless at this size and is recorded in section 15 as an observation; a neutral location for the
  exception (a `common` package) removes it.
- `admin` and `lab` depend on `api` for `ApiException`.
- The tools do not depend on Spring or on the service classes.

### 2.3 Layers and rules this code follows

1. Controllers validate and translate; they hold no business rule except parameter ranges.
2. The domain (`catalog`, `search`) is plain Java with no framework imports except the two `@Value` constructors in
   `CatalogStore` and the `@Component` on `SearchEngines`.
3. All mutable shared state is inventoried in section 9; everything else is immutable.
4. Every error the client may see is an `ApiException` or a framework exception converted by `ApiExceptionHandler`.
5. Anything flawed or dangerous (`LinearBookSearch` reachable through `engine=`, `LeakyRecommendationCache`, `/lab/*`) is
   gated by `booknest.lab.enabled`.

---

## 3. Build and configuration files

### 3.1 `pom.xml` (56 lines)

| Lines | Content | Explanation |
|---|---|---|
| 1-7 | XML header and a comment | states that Spring Boot 4.0.0 was never resolved on the generation machine and that no Maven wrapper is committed |
| 13-18 | parent `spring-boot-starter-parent` 4.0.0, empty `relativePath` | dependency and plugin management, Java and encoding defaults; `relativePath` empty prevents a parent lookup in the file system |
| 20-24 | `com.senior:booknest:1.0.0` | coordinates |
| 26-29 | `java.version` 21, UTF-8 | Java 21 language level and release |
| 31-45 | three dependencies | web, actuator, test |
| 47-55 | `finalName` `booknest`, `spring-boot-maven-plugin` | the executable jar is `target/booknest.jar`, which `start.sh` and `ensure_jar` rely on by name |

### 3.2 `application.properties` (35 lines)

Every key is documented in [07-CONFIGURATION.md](07-CONFIGURATION.md). Structure: application name; loopback address and
port; virtual-thread switch and three Tomcat limits written down at their framework defaults; actuator exposure limited to
`health,metrics` and `show-details=never`; fixture size; cache mode, bound and padding; empty admin token; lab mode off. The
design rule is that the packaged file is the secure configuration: any weakening needs an explicit override.

### 3.3 `env.example`

Template for the optional `.env` read by `scripts/lib.sh`. The name has no leading dot because the generation tool refuses
such paths; copy it with `cp env.example .env`. Contains six active keys (`BOOKNEST_PORT`, `BOOKNEST_HEAP`,
`BOOKNEST_SEED_BOOKS`, `BOOKNEST_SEED_CUSTOMERS`, `BOOKNEST_CACHE_MAX_ENTRIES`, `BOOKNEST_CACHE_PADDING_BYTES`) and one
commented line for `BOOKNEST_ADMIN_TOKEN` that the scripts ignore (observation O-04).

### 3.4 `.gitignore` and `.gitattributes`

`.gitignore` excludes `target/`, `.run/`, `.env`, `*.hprof`, `*.jfr`, `*.log`, IDE folders and `.DS_Store`: everything that can
contain a secret or is generated. `.gitattributes` forces LF line endings for `*.sh`, `*.java`, `*.md`, `*.xml`,
`*.properties`, `*.csv` and `env.example`, so shell scripts do not break when a Windows checkout rewrote line endings.

---

## 4. Main code, package `catalog`

The catalogue package holds the domain model and the only mutable state of the service (through `CatalogStore`).

### 4.1 `BookNestApplication` (13 lines, package `com.senior.booknest`)

`@SpringBootApplication` on the root package triggers component scanning of all sub-packages, so every `@Component`,
`@Service`, `@RestController`, `@RestControllerAdvice` and `@Configuration` below is discovered without further wiring.
`main` calls `SpringApplication.run(BookNestApplication.class, args)`: the program arguments (for example
`--server.port=20101`) become the highest-priority configuration source. Nothing else happens here; there is no custom
bootstrap, no `CommandLineRunner`.

### 4.2 `Genre` (enum, 30 lines)

Eight constants: FICTION, SCIENCE, HISTORY, TECHNOLOGY, FANTASY, MYSTERY, BIOGRAPHY, COOKING. The order matters:
`SyntheticData` picks genres by index modulo 8.

| Method | Behaviour |
|---|---|
| `static Optional<Genre> parse(String text)` | null gives empty; otherwise trims, upper-cases with `Locale.ROOT` (no Turkish-locale surprises) and returns the constant whose name equals the result. A linear scan over `values()`; eight constants make that irrelevant. Unknown text gives empty, never an exception |

Callers: `BookController` (query filter), `CsvImporter` (validation and conversion).

### 4.3 `Book` (record, 16 lines)

Components: `long id`, `String sku`, `String title`, `String author`, `Genre genre`, `int year`, `int priceMinor`,
`int ratingTenths`. Money is integer minor units, rating integer tenths: no floating point anywhere in the domain. Being a
record gives value `equals` and `hashCode`, which the tests use to compare whole result lists, and the JSON shape
(component names become field names, in declaration order, UNVERIFIED for Jackson under Boot 4). Immutable: the only
mutable component types would be collections, and there are none.

### 4.4 `Customer` (record, 5 lines)

`long id`, `String name`, `Genre favoriteGenre`. The favourite genre drives the recommendation score.

### 4.5 `Tokens` (final class, 49 lines)

The single tokenizer used by the linear search, the index builder and the query parser. Using one implementation is what
makes the two engines equivalent.

| Method | Behaviour | Complexity |
|---|---|---|
| `static List<String> of(String text)` | null or empty gives `List.of()`. Otherwise scans index `0..length` (inclusive, so the last token is flushed by treating position `length` as a non-word). A token is a maximal run of ASCII letters and digits; it is cut with `substring` and lower-cased with `Locale.ROOT`. Duplicates are kept, order of appearance is kept | O(length), allocates one list and one string per token |
| `static String textOf(Book book)` | `title + " " + author`, the searchable text of a book | O(length) |
| private `isWordChar(char)` | `a-z`, `A-Z`, `0-9` only; every other character (spaces, punctuation, accented letters) is a separator | O(1) |

Design consequence: non-ASCII letters split words (`Café` becomes `caf`); acceptable because the synthetic data is ASCII only,
stated in the class Javadoc. Digits are word characters, so the query `1950` matches an author or title containing it (the
equivalence test uses it).

### 4.6 `SyntheticData` (final class, 87 lines)

Deterministic fixture generator: every field is a pure function of the book index `i` (0-based). No randomness, no clock,
no `Random`: two runs and two machines produce byte-identical data.

Name tables: 12 adjectives, 15 nouns, 7 places, 10 first names, 10 last names (all invented).

| Method | Behaviour |
|---|---|
| `static List<Book> books(int count)` | negative count throws `IllegalArgumentException`. For `i` in `0..count-1` builds a `Book` with: `id = i + 1`; `sku = "BN-%06d"` of `i + 1`; `title(i)`; author `FIRST_NAMES[i mod 10] + " " + LAST_NAMES[(i / 10) mod 10]`; `genre = values()[i mod 8]`; `year = 1950 + (i*7) mod 75` (1950..2024); `priceMinor = 799 + (i*131) mod 4200` (799..4998); `ratingTenths = 20 + (i*13) mod 31` (20..50) |
| `static List<Customer> customers(int count)` | negative throws. `id = i + 1`, name from the same two tables, `favoriteGenre = values()[(i*3) mod 8]`; because 3 and 8 are coprime, 100 customers cover all eight genres |
| private `title(int i)` | picks `adjective = ADJECTIVES[i mod 12]`, `noun = NOUNS[(i/12) mod 15]`, `place = PLACES[(i/180) mod 7]`, `otherNoun = NOUNS[(i*7+3) mod 15]`, then a switch expression on `(i/7) mod 4`: case 0 `The <adjective> <noun>`, case 1 `<noun> of the <place>`, case 2 `A <adjective> <noun> in <place>`, default `<adjective> <noun> and the <otherNoun>` |

Why four templates: three of the four contain "the", one contains both "of" and "the", so multi-word queries such as `of the`
have matches (stated in the Javadoc and asserted by a test). Cost of generating 10,000 books: O(N) with a `String.format(Locale.ROOT, ...)`
per SKU (the explicit locale, added in the review round, keeps digits ASCII on any machine; `SeedCsv` and the tool printouts do the same),
negligible at start-up (ESTIMATE: a few milliseconds).

### 4.7 `CatalogSnapshot` (final class, 91 lines)

An immutable, internally consistent view of the whole catalogue.

Fields (all `final`): `long version`; `List<Book> books` (unmodifiable, ascending id order); `Map<Long,Book> byId`;
`Set<String> skus`; `Map<String,int[]> index` (token to ascending positions into `books`); `long nextId`.

Constructor `CatalogSnapshot(long version, List<Book> books)`:

1. `this.books = List.copyOf(books)` decouples the snapshot from the caller's list (O(N) copy) and rejects null elements.
2. Creates `ids` and `skuSet` hash structures pre-sized to `max(16, 2N)` to avoid rehashing.
3. Creates `building`, a `Map<String, List<Integer>>` used only during construction.
4. For each position `p` (ascending): puts the book in `ids`, adds the SKU, tracks the maximum id, tokenises
   `Tokens.textOf(book)`, removes duplicate tokens within the book through a `LinkedHashSet` and appends `p` to the posting
   list of each distinct token. Because positions are visited in ascending order, every posting list is ascending and free of
   duplicates by construction.
5. Freezes `building` into `Map<String,int[]>` with primitive arrays (less memory than `List<Integer>`, faster to scan).
6. Wraps the three maps/sets with `Collections.unmodifiableMap/Set` and sets `nextId = max + 1` (1 for an empty catalogue).

Cost: O(total tokens) time and memory. At 10,000 books with about 7 tokens per book that is about 70,000 postings (ESTIMATE).
Every import pays this cost again for the whole catalogue (see [ADR-004](adr/ADR-004-immutable-snapshot-copy-on-write.md)).

| Method | Behaviour |
|---|---|
| `long version()` | the snapshot version (1 for the seed, +1 per accepting import) |
| `List<Book> books()` | the unmodifiable list, ascending id order |
| `int size()` | number of books |
| `Book byId(long id)` | hash lookup, `null` if absent (boxing of `id`) |
| `boolean containsSku(String sku)` | hash lookup |
| `int[] postings(String token)` | the INTERNAL array for the token, or `null`; it is not copied (callers must not modify it; `IndexedBookSearch` never does) |
| `long nextId()` | `max id + 1`, used by the importer to assign ids |

Invariants: `books` is sorted by id only when the input is (true for the seed and for imports, which append with increasing
ids); `index` positions are valid indexes into `books`; nothing is mutated after construction.

### 4.8 `ImportReport` (record, 14 lines)

`int accepted`, `int rejected`, `List<String> errors` (at most the first ten messages), `int totalBooks` (catalogue size after
the import). It is the JSON response of `POST /admin/import` and is also logged with `toString`.

### 4.9 `CsvImporter` (final class, 204 lines)

Parses and validates CSV text as a pure function: it never mutates the catalogue. Constants: `HEADER`
(`sku,title,author,genre,year,priceMinor,ratingTenths`), `MAX_ROWS` 50,000, `MAX_ERRORS_REPORTED` 10, `SKU` pattern
`[A-Za-z0-9-]{1,32}`. Nested record `Outcome(List<Book> accepted, int rejected, List<String> errors)`. Private constructor
(utility class).

#### `static Outcome parse(String csv, CatalogSnapshot base)`

1. `records(csv, MAX_ROWS + 1)` tokenises the text, aborting as soon as more than 50,001 records (header included) have been
   produced, so a hostile body cannot make the parser build millions of records first.
2. If there are no records or the first record joined with commas is not exactly `HEADER`, throws
   `IllegalArgumentException` whose message starts with `header must be exactly: `.
3. For each data record (index `row` from 1): a record of one blank field is skipped (this is how whitespace-only lines are
   skipped; truly empty lines never became records); otherwise `validate(fields)` returns a problem text or null; if valid,
   the SKU is checked against the base catalogue and against SKUs already accepted in this file (`seenInFile`), producing
   `duplicate sku X`.
4. A rejected row increments the counter and, while fewer than ten messages exist, records `record <row>: <problem>`.
   `row` is the index in the record list (the header is record 0), not the physical line number; blank lines do not count.
5. An accepted row becomes a `Book` with `nextId++` (ids from `base.nextId()`), genre converted by
   `Genre.parse(text).orElseThrow()` (cannot fail after validation) and numbers parsed from the trimmed text.

Order of checks inside a row: field count, SKU, title, author, genre, year, price, rating, then duplicates. A row that is both
invalid and a duplicate reports the validation problem.

#### `private static String validate(List<String> fields)`

| Check | Message |
|---|---|
| exactly 7 fields | `expected 7 fields but found N` |
| SKU matches the pattern (not trimmed) | `sku must match [A-Za-z0-9-]{1,32}` |
| title not blank and at most 120 characters | `title must be 1-120 characters` |
| author not blank and at most 120 characters | `author must be 1-120 characters` |
| genre parses | `unknown genre` |
| year integer 1450 to 2100 | `year must be an integer 1450-2100` |
| price integer 0 to 1,000,000 | `priceMinor must be an integer 0-1000000` |
| rating integer 10 to 50 | `ratingTenths must be an integer 10-50` |

Numeric text is trimmed before parsing; SKU, title and author are not trimmed.

#### `private static Integer parseInt(String text)`

`Integer.valueOf(text.trim())`, returning `null` on `NumberFormatException` so the validator can phrase the message.

#### `static List<List<String>> records(String csv)` and `records(String csv, int maxRecords)`

Package-private (tests call them). The one-argument form delegates with `Integer.MAX_VALUE`. The tokenizer is a small state
machine over characters with two states, in quotes and not in quotes, and two flags (`anyContent`, and the current field
buffer):

| State | Input | Action |
|---|---|---|
| in quotes | `"` followed by `"` | append one literal quote, skip the second |
| in quotes | `"` otherwise | leave the quoted state (the next character is processed as unquoted: a comma ends the field, other text is appended to the same field) |
| in quotes | any other character, including `,` and line breaks | append |
| unquoted | `"` while the current field is empty | enter quotes, mark content |
| unquoted | `"` while the field is not empty | append as a literal character (a quote in the middle of an unquoted field is data) |
| unquoted | `,` | end the field |
| unquoted | `\n`, `\r`, or `\r\n` | end the record if there was any content (a bare empty line produces no record); `\r\n` counts once |
| unquoted | other | append |

A leading byte order mark (the character U+FEFF) is stripped first. At the end, an open quote throws
`IllegalArgumentException("unterminated quoted field")`; a final record without a trailing newline is added. After every
record `checkLimit` throws `IllegalArgumentException("too many rows, maximum is 50000")` when the record count exceeds
`maxRecords`. Complexity O(length) time; memory is the record lists, bounded by the row limit.

Properties worth stating: quoted fields may contain line breaks (they stay inside the field); a record such as `,` becomes two
empty fields and is rejected later with `expected 7 fields but found 2`; text after a closing quote is appended to the same
field (`"abc"def` becomes `abcdef`); the header comparison joins the parsed header fields with commas, so a fully quoted
header is also accepted (harmless).

### 4.10 `CatalogStore` (`@Component`, 84 lines)

Holds the current snapshot and the customers.

| Member | Detail |
|---|---|
| `MAX_BOOKS` | public constant 200,000 |
| `MAX_CUSTOMERS` | private constant 10,000 |
| `volatile CatalogSnapshot snapshot` | the only mutable field of the service state; volatile gives safe publication |
| `List<Customer> customers`, `Map<Long,Customer> customerById` | immutable after construction (`List.copyOf`, `Map.copyOf`) |

Constructor `CatalogStore(@Value("${booknest.seed.books:10000}") int seedBooks, @Value("${booknest.seed.customers:100}") int seedCustomers)`:
validates both ranges (`IllegalArgumentException` failing the application context), builds snapshot version 1 from
`SyntheticData.books(seedBooks)` and the customer list and map. Tests construct it directly (`new CatalogStore(100, 0)`).

| Method | Behaviour |
|---|---|
| `CatalogSnapshot snapshot()` | one volatile read, no lock; the hot path of every read request |
| `Optional<Customer> customer(long id)` | hash lookup over the immutable map |
| `List<Customer> customers()` | the immutable list |
| `synchronized ImportReport importCsv(String csv)` | see below |

`importCsv` step by step:

1. Reads the current snapshot as `base` (inside the monitor, so no other import can change it before this one publishes).
2. `CsvImporter.parse(csv, base)`: may throw `IllegalArgumentException` (bad header, unterminated quote, too many rows).
3. If nothing was accepted, returns a report with `accepted 0`, the rejection data and `base.size()`, and does NOT bump the
   version (so a re-sent file does not invalidate every cache key).
4. If `base.size() + accepted > MAX_BOOKS`, throws `IllegalArgumentException("catalogue limit of 200000 books would be exceeded")`;
   nothing has been published yet, so the store is unchanged.
5. Builds a new `ArrayList` with the old books followed by the accepted books, constructs `new CatalogSnapshot(base.version() + 1, all)`
   (rebuilding the index), assigns the volatile field (the single publication point) and returns the report with the new size.

Failure atomicity: every failure occurs before the volatile write, so an import either takes effect completely or not at all.
Readers during the rebuild keep using the old snapshot.

---

## 5. Main code, packages `search`, `cache`, `recommend`

### 5.1 `SearchQuery` (record, 27 lines)

Components `String text`, `Genre genre`, `int limit`, `int offset`. Constants `MAX_LIMIT` 100 and `MAX_OFFSET` 10,000. The compact
constructor normalises `text` (null becomes the empty string) and validates `limit` (1..100) and `offset` (0..10,000),
throwing `IllegalArgumentException` with the messages `limit must be 1..100` and `offset must be 0..10000`. The controller
converts that exception into HTTP 400. Because validation lives in the record, no search implementation can receive an
invalid query.

### 5.2 `SearchResult` (record, 14 lines)

`int total` (matches before paging) and `List<Book> items` (the requested page).

### 5.3 `BookSearch` (interface, 12 lines)

`String name()` (stable short name used in responses and in the lab override) and
`SearchResult search(CatalogSnapshot snapshot, SearchQuery query)`. Contract: all implementations return identical results.
It is a strategy interface; the snapshot is passed in, so engines hold no state and are trivially thread-safe.

### 5.4 `SearchOrdering` (package-private final class, 32 lines)

| Member | Behaviour |
|---|---|
| `Comparator<Book> ORDER` | rating descending (`Integer.compare(b, a)`), then id ascending |
| `static SearchResult page(List<Book> matches, SearchQuery query)` | copies the matches into a new list (the caller's list is not modified), sorts with `ORDER` (O(m log m), stable), computes `total`, `from = min(offset, total)`, `to = min(total, from + limit)` and returns `total` plus `List.copyOf(sorted.subList(from, to))` |

One ordering and one paging rule for every engine is what turns "identical results" into a property of the code. Offsets past the
end give an empty page with the correct total.

### 5.5 `LinearBookSearch` (final class, 36 lines): the flawed baseline

`name()` returns `linear`. `search`: tokenises the query once; then for every book in the snapshot: skips it if a genre filter
is present and does not match; otherwise includes it when the query has no tokens or when
`Tokens.of(Tokens.textOf(book)).containsAll(wanted)` holds. The result goes through `SearchOrdering.page`.

Why it is a hotspot: it re-tokenises the title and author of every book on every query (N token lists, each built from many
small strings), and `containsAll` on a list is O(query tokens x book tokens). Cost O(N x text length) per request. It is correct,
which is the point: scenario S01-04 shows a CPU profile of correct but wasteful code. The empty query is cheap for the linear
engine (no tokenisation, `wanted.isEmpty()` short-circuits) but still copies and sorts all books.

### 5.6 `IndexedBookSearch` (final class, 83 lines)

`name()` returns `indexed`.

`search(snapshot, query)`:

1. `wanted` = the distinct query tokens in order (`LinkedHashSet` over `Tokens.of`).
2. Empty `wanted`: iterates all books, applies the genre filter, and returns `SearchOrdering.page(matches, query)`. This is a
   full scan plus a full sort (O(N log N)): the worst case of this engine.
3. Otherwise looks up the posting list of each token; if any token is unknown the result is immediately
   `new SearchResult(0, List.of())`.
4. Sorts the posting lists by length (shortest first) so the running intersection stays small, then intersects pairwise while the
   running result is non-empty.
5. Maps the surviving positions to books, applies the genre filter AFTER the intersection (a post-filter; pre-filtering by genre
   would need a genre-specific index), and pages through `SearchOrdering`.

`static int[] intersect(int[] a, int[] b)` (package-private for tests): two-pointer merge on ascending arrays into an output
array of size `min(|a|, |b|)`, trimmed with `Arrays.copyOf`. It never modifies its inputs, which matters because
`lists.get(0)` can be the snapshot's live posting array. Complexity O(|a| + |b|).

Cost summary: O(sum of the involved posting lists) plus O(m log m) for the ordering. For a common word such as `the` (about 75
percent of the fixture, see [05-NOTES.md](05-NOTES.md) section 2.10) the sort dominates and the advantage over the linear engine
shrinks (the index replaces tokenisation, not sorting).

### 5.7 `SearchEngines` (`@Component`, 28 lines)

Holds one instance of each engine as final fields (engines are stateless, so sharing is safe). `indexed()` and `linear()` return
them; `byName(String name)` is a switch expression returning the engine or `null` for an unknown name. Production traffic
always uses `indexed()`; the controller reaches `byName` only in lab mode. The class carries no `@ConditionalOnProperty`: the
linear engine exists in every run but is unreachable through HTTP without lab mode.

### 5.8 `RecommendationCache` (interface, 16 lines) and `CacheStats` (record, 14 lines)

Interface: `Optional<CachedRecommendation> get(String key)`, `void put(String key, CachedRecommendation value)`, `void clear()`
(also resets statistics) and `CacheStats stats()`. Implementations are thread-safe. `CacheStats(String mode, long hits, long misses,
long evictions, int size, int maxEntries)` with `maxEntries` -1 meaning unbounded.

### 5.9 `CachedRecommendation` (record, 13 lines)

`long catalogVersion`, `List<Book> books`, `byte[] padding`. The padding is deliberate ballast sized by
`booknest.cache.padding-bytes` so each entry has a realistic, tunable footprint and a leak becomes visible in a heap histogram
after a few thousand requests. As a record with an array component it has identity-based array `equals`; nothing compares
entries, so that is irrelevant.

### 5.10 `BoundedRecommendationCache` (final class, 65 lines): the correct implementation

State: `maxEntries`, a `LinkedHashMap<String,CachedRecommendation>` created with initial capacity 16, load factor 0.75 and
`accessOrder = true`, and three `long` counters (`hits`, `misses`, `evictions`) that are plain fields protected by the same lock.
The map is an anonymous subclass overriding `removeEldestEntry`: after each insertion of a new key, when `size() > maxEntries`
it increments `evictions` and returns true, so the eldest (least recently used) entry is removed.

| Method | Behaviour |
|---|---|
| constructor | rejects `maxEntries < 1` with `IllegalArgumentException` |
| `synchronized Optional<CachedRecommendation> get(String key)` | `map.get` (which moves the entry to the most-recently-used end), counts a hit or a miss |
| `synchronized void put(String key, CachedRecommendation value)` | `map.put`; may trigger one eviction |
| `synchronized void clear()` | empties the map and zeroes the three counters |
| `synchronized CacheStats stats()` | `new CacheStats("bounded", hits, misses, evictions, map.size(), maxEntries)` |

Why `get` is `synchronized`: in access order a read reorders the internal linked list, so a read is a structural modification.
Why a single lock is adequate: every critical section is O(1) and allocation-free except `stats`. At very high concurrency the
monitor becomes a contention point; striped caches or Caffeine are alternatives ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)).
Invariant: `size <= maxEntries` at every point where the lock is free (asserted by the concurrent test through `stats()`).
Putting an existing key replaces the value and counts as an access; it does not evict.

### 5.11 `LeakyRecommendationCache` (final class, 47 lines): the flawed baseline

Same interface over an ordinary `HashMap` with `synchronized` methods and `hits` and `misses` counters. No bound, no eviction,
`evictions` is always reported as 0 and `maxEntries` as -1. `clear()` resets the map and the two counters. Reachable only
through `CacheConfig` with lab mode on. Its flaw is not a coding error in the class; it is the absence of a bound combined with
a key that contains client-controlled data (`session`). Retained memory grows by one padding array plus overhead per distinct key.

### 5.12 `CacheConfig` (`@Configuration`, 28 lines)

One `@Bean RecommendationCache recommendationCache(@Value mode, @Value maxEntries, @Value labEnabled)` (package-private method,
which the unit test calls directly). A switch expression on the mode string: `bounded` returns a `BoundedRecommendationCache`;
`leaky` requires `labEnabled` and otherwise throws `IllegalStateException("booknest.cache.mode=leaky is a lab-only flawed baseline;
also set booknest.lab.enabled=true")`; any other value throws `IllegalStateException`. Fail-fast: a wrong value stops the application
at start-up. The mode is case sensitive.

### 5.13 `Recommendation` (record, 16 lines)

`long customerId`, `long catalogVersion`, `boolean cacheHit`, `List<Book> items`. The JSON response of `GET /recommendations`.

### 5.14 `RecommendationService` (`@Service`, 102 lines)

Constants `DEFAULT_LIMIT` 10 and `MAX_LIMIT` 50. Constructor takes the store, the cache and
`@Value("${booknest.cache.padding-bytes:65536}") int paddingBytes`, rejecting values outside 0..1,048,576.

#### `Recommendation recommend(long customerId, int limit, String session)`

1. Reads the snapshot once (`store.snapshot()`); every later step uses this one snapshot, so version, key and computation agree
   even if an import publishes meanwhile.
2. Looks up the customer; unknown id throws `ApiException(404, "customer_not_found", "no customer with id N")`.
3. Builds the key `version|customerId|limit|session`.
4. `cache.get(key)`: on a hit returns `new Recommendation(customerId, cached.catalogVersion(), true, cached.books())`.
5. On a miss computes `topBooks(snapshot, customer.favoriteGenre(), limit)`, stores
   `new CachedRecommendation(version, top, new byte[paddingBytes])` and returns it with `cacheHit` false.

Two concurrent misses for the same key both compute and both put (no stampede protection); the results are identical and the
second put simply replaces the first, so the effect is duplicate work, not wrong data. The padding array is allocated on every
miss.

#### `static int score(Book book, Genre favourite)`

`ratingTenths * 10 + (genre == favourite ? 150 : 0) + max(0, year - 2000)`. Integers only. Package-private; tested directly.

#### `static List<Book> topBooks(CatalogSnapshot snapshot, Genre favourite, int limit)`

Bounded min-heap selection. A private record `Scored(int score, Book book)`. The comparator `worstFirst` orders by score ascending
and, for equal scores, by id DESCENDING, so the head of the `PriorityQueue` is the worst kept candidate (lowest score, and among
equals the highest id, which loses the tie-break). For each book: add while the heap has fewer than `limit` elements; otherwise
replace the head only when the candidate compares greater than the head (strictly better). At the end the heap contents are
sorted with `worstFirst.reversed()` to get best first, mapped to books and returned as an immutable list. Complexity O(N log k)
with k at most 50; allocation: one `Scored` per book (garbage) plus the heap. The tie-break (lower id wins) matches the test's
independently written expectation.

---

## 6. Main code, packages `api`, `admin`, `lab`

### 6.1 `ApiException` (final class, 24 lines)

`RuntimeException` carrying `int status`, `String code` and a message that is safe to show to a client. Accessors `status()` and
`code()`. Unchecked so that service code can throw it without signatures changing; `serialVersionUID` 1. Thrown by controllers,
`RecommendationService`, `AdminAuth` and `LabController`.

### 6.2 `ApiError` (record, 11 lines)

`int status`, `String error`, `String message`: the single error body of the API. Documented never to contain stack traces,
class names or internal paths.

### 6.3 `ApiExceptionHandler` (`@RestControllerAdvice`, 43 lines)

Extends `ResponseEntityExceptionHandler` so the framework keeps its correct status for standard MVC problems (unknown path 404,
parameter type mismatch 400, missing parameter 400, wrong method 405, unsupported media type 415, and so on) while this class
replaces the body.

| Method | Behaviour |
|---|---|
| `@ExceptionHandler(ApiException.class) handleApi` | returns the exception's status with `ApiError(status, code, message)` |
| `@ExceptionHandler(Exception.class) handleUnexpected` | logs at SEVERE with the stack trace (`java.util.logging`) and returns status 500 with `ApiError(500, "internal_error", "unexpected server error")`. The client never sees the cause |
| `@Override handleExceptionInternal(Exception, Object body, HttpHeaders, HttpStatusCode, WebRequest)` | the single hook through which the framework's standard handlers produce their response; replaces whatever body they built with `ApiError(statusCode.value(), "request_error", reason)` where `reason` is the HTTP reason phrase (pattern-matching `instanceof HttpStatus`, else `request error`). The framework's headers (for example `Allow` on a 405) are preserved |

Resolution order: Spring picks the most specific `@ExceptionHandler` method for an exception. `ApiException` goes to `handleApi`;
the standard MVC exceptions are claimed by the inherited handler method of `ResponseEntityExceptionHandler`, which lists them
explicitly, so they do not fall into the `Exception.class` catch-all; everything else reaches `handleUnexpected`. UNVERIFIED on
Boot 4 (check C-15 and the tests `errorBodiesNeverLeakInternals`, `numericParametersAreValidated`).

### 6.4 `BookController` (`@RestController`, 90 lines)

Record `BooksResponse(int total, int limit, int offset, String engine, long catalogVersion, List<Book> items)`. Constructor
injection of `CatalogStore`, `SearchEngines` and `@Value("${booknest.lab.enabled:false}") boolean labEnabled`.

#### `GET /books` (`search`)

Parameters: `q` (default empty), `genre` (optional), `limit` (default 20), `offset` (default 0), `engine` (optional).

1. `q` longer than 100 characters: `ApiException(400, "invalid_parameter", "q must be at most 100 characters")`.
2. A non-blank `genre` is parsed with `Genre.parse`; unknown gives `ApiException(400, "invalid_parameter", "unknown genre")`. A
   blank genre means no filter.
3. Constructs `SearchQuery(q, genre, limit, offset)`; its `IllegalArgumentException` is converted to
   `ApiException(400, "invalid_parameter", <message>)`.
4. Default engine is `engines.indexed()`. When `engine` is present: lab mode off gives 400 ("the engine override is available only
   in lab mode", even for `engine=indexed`); lab mode on resolves `engines.byName(engine)` and an unknown name (including the
   empty string) gives 400 ("engine must be linear or indexed").
5. Reads `store.snapshot()` ONCE, searches, and answers `BooksResponse(total, limit, offset, engineName, snapshot.version(), items)`.
   The echoed `limit` and `offset` are the validated request values.

Non-numeric `limit` or `offset` never reach this method: Spring's type conversion raises `MethodArgumentTypeMismatchException`,
answered 400 `request_error` by the handler.

#### `GET /books/{id}` (`byId`)

`@PathVariable long id`; `store.snapshot().byId(id)`; `null` gives `ApiException(404, "book_not_found", "no book with id N")`.
Negative or huge ids are simply not found; a non-numeric id is a 400 `request_error`.

### 6.5 `RecommendationController` (`@RestController`, 42 lines)

`SESSION` pattern `[A-Za-z0-9_-]{1,64}`. `GET /recommendations` with `customerId` (required `long`), `limit` (default 10) and
`session` (default `default`). Checks `limit` in 1..50 and the session pattern (both 400 `invalid_parameter`), then delegates
to `RecommendationService.recommend`. The session pattern is a deliberate half-measure: it prevents hostile characters but
still allows an unbounded NUMBER of distinct values, which is exactly the leak trigger the flawed cache needs.

### 6.6 `CacheStatsController` (`@RestController`, 23 lines)

`GET /cache/stats` returns `cache.stats()`. Read-only, unauthenticated: it exposes counters only.

### 6.7 `AdminAuth` (`@Component`, 35 lines)

Field `byte[] token` (the configured token as UTF-8; empty array when unset). `require(String presented)`:

1. empty token: `ApiException` 503 `admin_disabled` for everyone, even a caller presenting a token (the check does not look
   at the header at all);
2. otherwise a null or non-matching header gives `ApiException` 401 `unauthorized`; the comparison is
   `MessageDigest.isEqual(token, presented.getBytes(UTF_8))`, which does not exit early on the first differing byte, so its
   timing depends on the length of the secret and not on the position of a mismatch.

The token is read once at construction (`@Value("${booknest.admin.token:}")`); changing it needs a restart.

### 6.8 `AdminController` (`@RestController`, 88 lines)

Constant `MAX_BODY_BYTES` 5 MiB. Constructor injection of `AdminAuth`, `CatalogStore`, `RecommendationCache`. Logging through
`java.util.logging` (`Logger`, INFO level): exactly one line per successful import and one per cache clear.

#### `POST /admin/import` (`importCsv`)

Parameters: optional header `X-Admin-Token` (`required = false` so a missing header reaches `AdminAuth` as `null` instead of
becoming a framework 400), and the raw `HttpServletRequest` (the body is read by hand to enforce the size limit and the exact
media type).

1. `auth.require(token)`: 503 or 401 before anything else, so an unauthenticated caller learns nothing about the media-type or size
   rules and costs the server no body read.
2. Media type: the `Content-Type` header lower-cased (`Locale.ROOT`), cut at the first `;`, trimmed; must equal exactly `text/csv`
   (parameters such as `; charset=utf-8` are allowed), else `ApiException(415, "unsupported_media_type", "Content-Type must be text/csv")`.
   A missing header is rejected too, and so is a near-miss such as `text/csvx` or `application/csv`.
3. `request.getInputStream().readNBytes(MAX_BODY_BYTES + 1)`: reads at most 5 MiB plus one byte; more than 5 MiB gives
   `ApiException` 413 `payload_too_large` without ever holding the whole oversized body. A body up to 5 MiB IS held fully in memory
   as a `byte[]` and then as a `String` (observation O-12, OPEN).
4. Strict UTF-8 decode: `StandardCharsets.UTF_8.newDecoder()` with `onMalformedInput(REPORT)` and `onUnmappableCharacter(REPORT)`. Invalid
   bytes (FIXED, review round: they used to be silently replaced) give `ApiException(400, "invalid_csv", "body is not valid UTF-8")` and
   the catalogue is untouched.
5. `store.importCsv(text)`. On success logs one `java.util.logging` INFO line `admin import: bytes=N report=<ImportReport>` and returns the
   report as JSON. `IllegalArgumentException` (bad header, unterminated quote, too many rows, catalogue ceiling) becomes
   `ApiException(400, "invalid_csv", <message>)`.

An `IOException` from the input stream (for example a client that disconnects) propagates and is answered by the catch-all as 500
`internal_error`.

#### `POST /admin/cache/clear` (`clearCache`)

`auth.require(token)`, `cache.clear()`, logs one INFO line `admin cache clear` (no token, no caller data), returns `{"status":"cleared"}`.
Used by scenarios to reach a known state.

### 6.9 `HotspotMath` (final class, 13 lines)

`static long fib(int n)`: naive recursive Fibonacci `n < 2 ? n : fib(n-1) + fib(n-2)`, exponential time, deliberately. The caller
bounds `n` (the controller caps it at 40). `fib(20)` is 6765 (asserted by an API test) and `fib(30)` is 832,040.

### 6.10 `LabController` (`@RestController` plus `@ConditionalOnProperty(name="booknest.lab.enabled", havingValue="true")`, 76 lines)

The bean exists only in lab mode; without it the three paths do not exist and answer 404 through the standard handler. Fields:
`private static final Object LOCK` (the shared monitor) and `private static volatile long sink` (a write target that prevents the
JIT compiler from deleting the computation as dead code).

| Endpoint and method | Parameters and caps | Behaviour |
|---|---|---|
| `GET /lab/allocate` `allocate` | `kb` 1..1024 (default 64), `count` 1..10,000 (default 100), `kb x count` at most 65,536 KiB | validation failure: 400 `invalid_parameter`. Loops `count` times allocating `new byte[kb * 1024]`, writes the first and last byte, accumulates a checksum, stores it in `sink`, returns `{"allocatedKiB": kb*count, "checksum": ...}`. Nothing is retained, so the live set stays small while the allocation rate is controlled by the caller |
| `GET /lab/cpu` `cpu` | `n` 1..40 (default 30) | returns `{"n": n, "fib": HotspotMath.fib(n)}` after storing the value in `sink`; naive recursion makes a clear call tree in a CPU profile |
| `GET /lab/contend` `contend` | `holdMs` 0..200 (default 50) | `synchronized (LOCK)` around `Thread.sleep(holdMs)`; concurrent callers show as BLOCKED on the monitor. An interrupt restores the interrupt flag and answers 503 `interrupted`. Returns `{"heldMs": holdMs}` |

The response maps are `Map.of`, so key order in the JSON is unspecified; tests assert on individual key-value substrings.
`Thread.sleep` inside `synchronized` is the anti-pattern the scenario S01-05 teaches; on Java 21 it also pins a virtual thread to
its carrier (section 9.7).

### 6.11 `Cli` (package-private final class, 66 lines)

Strict argument parser for the command-line tools. `static Cli parse(String[] args, Set<String> valueKeys, Set<String> flagKeys)`:
every argument must start with `--`; a flag key is recorded; a value key consumes the next argument (error `--key needs a value` when
absent); anything else is `unknown option: --key`; a non-option argument is `unexpected argument: X`. Accessors:
`string(key, default)`, `integer(key, default, min, max)` (trimmed, error `--key must be an integer, was: X` or
`--key must be min..max, was V`) and `flag(key)`. Every error is an `IllegalArgumentException` that each tool prints with a usage
line before `System.exit(2)`. A value that itself begins with `--` is accepted as the value of the preceding key.

### 6.12 `LoadGenerator` (final class, 324 lines)

Bounded, loopback-only HTTP load generator. State: an `HttpClient` (HTTP/1.1, connect timeout `min(timeout, 5 s)`), the URL template,
the timeout, a `LatencyRecorder`, atomic counters (`sent`, `timeouts`, `connectionErrors`, `dropped`) and a
`ConcurrentHashMap<Integer, AtomicLong>` of status counts (synthetic keys -1 for connection errors and -2 for timeouts).

| Method | Behaviour |
|---|---|
| `main` | parses options (`url`, `mode`, `users`, `rate`, `duration`, `warmup`, `requests`, `timeout-ms`, `max-inflight`, no flags), validates ranges (see [07-CONFIGURATION.md](07-CONFIGURATION.md) section 7.1), rejects `--requests` with open mode, calls `requireLoopback`, computes `t0`, `measureStart = t0 + warmup`, `deadline = t0 + warmup + duration`, runs the chosen model and prints the report. Usage errors print to standard error and exit with status 2 |
| `usage(String)` | prints `error: MESSAGE` and the usage text, `System.exit(2)` |
| `static void requireLoopback(String)` | expands the template with `n = 0`, requires scheme `http`, no user info and a host in `{127.0.0.1, localhost, [::1]}`; otherwise `IllegalArgumentException("refusing non-loopback target: host")` |
| `static String expand(String, long n)` | replaces `{n}` with the sequence number and `{c}` with `1 + (n mod 100)` |
| `runClosed(users, requestLimit, measureStart, deadline)` | starts `users` platform threads named `load-user-i`; each loops until the deadline: takes the next sequence number from a shared `AtomicLong`, stops when a request limit is reached, sends one request and measures from the moment it begins. A thread exits when interrupted. Joins all |
| `runOpen(rate, maxInflight, t0, measureStart, deadline)` | single scheduling loop on the calling thread with a virtual-thread-per-task executor and a `Semaphore(maxInflight)`. `interval = 1e9 / rate`; request `n` has intended time `t0 + n*interval`; the loop parks until then (`LockSupport.parkNanos`); when behind it dispatches immediately and records the lag; when no permit is free the arrival is counted as dropped and skipped; otherwise the request runs on a virtual thread with latency measured from the INTENDED time. After the deadline it shuts the executor down and awaits termination up to `timeout + 5 s`. Returns the maximum lag in milliseconds |
| `execute(n, startNanos, measured)` | builds a GET with the timeout, sends it with `BodyHandlers.discarding()`, classifies the result: `HttpTimeoutException` is a timeout (status -2), other `IOException` a connection error (-1), `InterruptedException` restores the flag and returns false. `sent` is incremented for EVERY request (warm-up included); the status count, the timeout and connection-error counters and the latency sample are recorded ONLY when the request belongs to the measured window (`measured`; FIXED in the review round, they used to include warm-up). Redirects are not followed |
| `report(mode, level, warmup, measuredNanos, maxLagMs)` | sorts the recorded latencies and prints the key=value lines (numbers formatted with `Locale.ROOT`, so the decimal separator is always a dot): mode and level, `sent` (all requests including warm-up), `measured_completed`, `success_2xx`, `errors` (non-2xx statuses, timeouts and connection errors in the window plus `dropped`), `dropped`, `timeouts`, `connection_errors`, `measured_seconds`, `throughput_rps` (completed measured requests divided by measured seconds), `p50_ms`, `p95_ms`, `p99_ms`, `max_ms`, `generator_max_lag_ms`, `percentiles_optimistic=true` when `dropped > 0` OR `timeouts + connection_errors > 0`, then one line per status (`status_200`, `status_timeout`, `status_connection_error`, ...) |
| `percentile(sorted, p)` | nearest rank: `ceil(p/100 * n) - 1`, clamped |
| nested `LatencyRecorder` | `synchronized add` into a doubling `long[]`; `synchronized sortedCopy` |

Properties and caveats are collected in section 15 (observations O-05 and O-06, both FIXED in the review round): statuses, timeouts
and connection errors now cover the measured window only (as the percentiles do), and `percentiles_optimistic=true` is now also printed when
timeouts or connection errors occurred, because those requests have no latency sample. Remaining property: percentiles cover completed
requests only, so a run with many failures still reports flattering percentiles for the survivors; read `errors` first.

### 6.13 `GcWorkload` (final class, 145 lines)

Allocation workload for collector comparison. Options `seconds`, `live-mb`, `threads`. It refuses a live set above 80 percent of the
maximum heap, builds the live set as 64 KiB blocks in an `ArrayList`, copies them into an `Object[]` with `toArray()` and then sets the
list variable to `null` (FIXED in the review round; before, the original list stayed reachable from `main`, so replaced blocks might not
have died and the live set could have been larger than `--live-mb`; the array is now the only owner), then starts `threads` workers. Each worker,
until the deadline, allocates a short-lived 16 KiB array, touches its first and last byte (into a local checksum), with probability 1 in
1,000 replaces a random live block under a lock (so blocks are promoted and old ones die, a generational pattern), and records the
operation's duration in a per-thread histogram whose bucket is `floor(log2(micros))`. After joining, histograms are merged; the p99
bucket and the highest non-empty bucket are reported as power-of-two microsecond UPPER bounds. Collector beans are enumerated; pause
counts and times are summed over beans whose names contain neither "Cycles" nor "Concurrent" (their time overlaps application
work). Printed keys: `seconds`, `live_mb`, `threads`, `max_heap_mb`, `gc_beans` (all names, joined by `|`), `ops`, `ops_per_sec`,
`op_latency_p99_upper_bound_us`, `op_latency_max_upper_bound_us`, `gc_pause_count`, `gc_pause_total_ms`, `checksum`. The GC log
remains the authoritative record because bean names differ between collectors and JDK builds (UNVERIFIED, check C-04). `ops_per_sec`
is formatted with `Locale.ROOT`.

### 6.14 `OomDrill` (final class, 73 lines)

Controlled OutOfMemoryError for a disposable JVM. Options `--guard`, `--limit-mib` (default 4096, 1..8192). Prints `max_heap_mib` first.
The block size is 256 KiB (`BLOCK_BYTES`), four blocks per MiB. FIXED in the review round: it used to be 1 MiB arrays, which under G1
with 1 MiB regions are humongous (at least half a region) and each occupied two regions, so the retained figure depended on region
layout. 256 KiB is below half of the smallest G1 region (512 KiB threshold), so the blocks are ordinary objects.

- Default mode: appends 256 KiB blocks to a list until `OutOfMemoryError`, catches it, clears and nulls the list, then prints
  `oom_caught=true`, `retained_mib` (blocks retained divided by four) and `jvm_alive_after_oom=true`. If `limit-mib` is reached first it
  clears the list and prints `safety_cap_reached=true`, `retained_mib`, `oom_caught=false`.
- `--guard`: budget (in blocks) = `min(limit, quarter of the maximum heap in MiB)`; allocates blocks while `retained < budget` (so it
  cannot throw in a heap that is not otherwise loaded); prints `guard_budget_mib`, `guard_stopped=true`, `retained_mib`, `oom_caught=false`
  and returns. FIXED: the budget used to be half of the heap with 1 MiB arrays, which could itself raise the error.

`oom-drill.sh` runs both modes in a `-Xmx64m` JVM. It prefixes the guard run's output lines with `guard_` unless they already start with
`guard_` (section 11.12), so the guard keys it prints are `guard_max_heap_mib`, `guard_budget_mib`, `guard_stopped`, `guard_retained_mib`
and `guard_oom_caught`.

With `-XX:+HeapDumpOnOutOfMemoryError` the JVM writes the dump at the moment the error is raised even though the program catches it
(check C-17; UNVERIFIED until run). Observation O-02 (guard budget under humongous allocation) is FIXED; the retained figure still
depends on young-generation sizing, which is why the scenario asserts a wide band.

### 6.15 `LookupBenchmark` (final class, 113 lines)

Hand-written timing harness (not JMH, [ADR-009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md)). Options `size`, `lookups`, `rounds`.
Builds an `ArrayList<Book>` and a `HashMap<String,Book>` keyed by SKU over `SyntheticData.books(size)`, then `lookups` SKUs at
positions `(i * 7919) mod size` (a prime stride spreads the positions) and the matching positions. For rounds `-1` (warm-up, discarded)
to `rounds - 1` it times three loops: `arraylist_scan` (nested loop comparing `sku().equals(key)` and breaking at the first hit, O(N)
per lookup), `hashmap_get` (O(1) expected) and `arraylist_index` (`list.get(position)`, O(1)); sums book ids into checksums so the JIT
cannot remove the loops; records `elapsed / lookups` per round. Prints min, mean and max nanoseconds per lookup for each of the three
patterns, the checksum and the note `indicative only; hand-written harness, not JMH`. Integer division of the elapsed time by the
lookup count rounds a sub-nanosecond mean to zero (S01-09 handles that case).

### 6.16 `SeedCsv` (final class, 95 lines)

Writes the deterministic fixture as CSV so it can be inspected and re-imported. Options `out` (required), `books`, `customers`,
`extra`. Creates the directory, writes `books.csv` (header plus rows in exactly the format the importer accepts), `customers.csv`
(`id,name,favoriteGenre`) and, when `extra > 0`, `extra-books.csv` with `extra` NEW books whose SKUs are `NX-00001` onward and whose
titles are prefixed `Imported ` (these import cleanly into the default catalogue). `row` and `escape` build lines; a value containing a
comma, a quote or a newline is quoted with doubled inner quotes. Only these three fixed file names are written. A file-system error
propagates as an exception with a stack trace and exit status 1.

---

## 7. Annotation reference

| Annotation | Where | Meaning here |
|---|---|---|
| `@SpringBootApplication` | `BookNestApplication` | enables auto-configuration, component scan from `com.senior.booknest`, configuration properties |
| `@Component` | `CatalogStore`, `SearchEngines`, `AdminAuth` | singleton beans discovered by the scan |
| `@Service` | `RecommendationService` | singleton bean, same mechanism, communicates the layer |
| `@Configuration` and `@Bean` | `CacheConfig.recommendationCache` | factory method choosing the cache implementation; the returned object is a singleton |
| `@Value("${key:default}")` | constructors and one bean method | injects a property with a default; resolved once at construction |
| `@RestController` | all controllers | `@Controller` plus `@ResponseBody`: return values are written as JSON by the message converter |
| `@RestControllerAdvice` | `ApiExceptionHandler` | global exception handling for all controllers |
| `@ExceptionHandler(X.class)` | `ApiExceptionHandler` | maps exception types to responses |
| `@GetMapping("/path")`, `@PostMapping("/path")` | controllers | route and method |
| `@RequestParam(name, defaultValue, required)` | controllers | query parameters with defaults; `required = false` yields null |
| `@PathVariable("id")` | `BookController.byId` | path segment converted to `long` |
| `@RequestHeader(name = "X-Admin-Token", required = false)` | `AdminController` | optional header |
| `@ConditionalOnProperty(name, havingValue)` | `LabController` | the bean (and so its mappings) exists only when the property equals `true` |
| `@Override` | strategy and cache implementations, `ApiExceptionHandler` | compiler-checked overriding |
| `@Test`, `@BeforeEach` (JUnit Jupiter) | tests | test method and per-test setup |
| `@SpringBootTest(webEnvironment = RANDOM_PORT, properties = "key=value")` | `BookNestApiTest`, `SecureDefaultsApiTest` | starts the full application on a random loopback port; `properties` have the highest priority |

No `@Transactional` appears anywhere (there is no database, so no transaction boundary exists; the closest equivalent is the single
volatile write of `CatalogStore.importCsv`). No `@Autowired` is used: constructor injection only, so every dependency is final and
beans are constructible in plain unit tests. No `@Scheduled`, no `@Async`, no AOP.

---

## 8. Runtime call flows

### 8.1 Start-up

```mermaid
sequenceDiagram
    participant Script as "scripts/start.sh"
    participant JVM as "JVM (java -jar)"
    participant Boot as "SpringApplication"
    participant Ctx as "ApplicationContext"
    participant Store as "CatalogStore"
    participant Cfg as "CacheConfig"
    Script->>JVM: java options, jar, program arguments, env BOOKNEST_ADMIN_TOKEN
    JVM->>Boot: main(args)
    Boot->>Ctx: load application.properties, environment, arguments
    Ctx->>Store: construct with seed books and customers (validated)
    Store->>Store: SyntheticData.books, new CatalogSnapshot version 1 (builds the index)
    Ctx->>Cfg: recommendationCache(mode, maxEntries, labEnabled)
    Cfg-->>Ctx: BoundedRecommendationCache or LeakyRecommendationCache or IllegalStateException
    Ctx->>Ctx: construct RecommendationService (padding check), AdminAuth, SearchEngines
    Ctx->>Ctx: LabController only when booknest.lab.enabled is true
    Ctx->>Ctx: start Tomcat on 127.0.0.1 and the server.port
    Script->>Ctx: poll GET /actuator/health until status UP or 90 s elapsed
```

Failure at any constructor aborts start-up; `start.sh` then reports a timeout and the log tail.

### 8.2 `GET /books?q=garden` (success)

```mermaid
sequenceDiagram
    participant C as "Client"
    participant T as "Tomcat thread"
    participant BC as "BookController.search"
    participant SE as "SearchEngines"
    participant CS as "CatalogStore"
    participant IX as "IndexedBookSearch"
    participant SO as "SearchOrdering"
    C->>T: GET /books?q=garden&limit=2
    T->>BC: dispatch, parameters bound and defaulted
    BC->>BC: validate q, genre, build SearchQuery (limit and offset checked)
    BC->>SE: indexed()
    BC->>CS: snapshot() one volatile read
    BC->>IX: search(snapshot, query)
    IX->>IX: tokens, posting lists, smallest first, intersect, genre post-filter
    IX->>SO: page(matches, query)
    SO-->>IX: SearchResult total and one page
    IX-->>BC: SearchResult
    BC-->>T: BooksResponse total, limit, offset, engine, catalogVersion, items
    T-->>C: 200 JSON
```

### 8.3 `GET /books` failure paths

```mermaid
flowchart TD
    R["GET /books"] --> L1{"q longer than 100 chars?"}
    L1 -->|"yes"| E1["ApiException 400 invalid_parameter"]
    L1 -->|"no"| G1{"genre present and unknown?"}
    G1 -->|"yes"| E2["ApiException 400 invalid_parameter unknown genre"]
    G1 -->|"no"| Q1{"limit 1..100 and offset 0..10000?"}
    Q1 -->|"no"| E3["ApiException 400 invalid_parameter with the SearchQuery message"]
    Q1 -->|"yes"| EN{"engine parameter present?"}
    EN -->|"no"| OK["search with the indexed engine, 200"]
    EN -->|"yes and lab off"| E4["ApiException 400 engine override only in lab mode"]
    EN -->|"yes and lab on"| EN2{"name is linear or indexed?"}
    EN2 -->|"no"| E5["ApiException 400 engine must be linear or indexed"]
    EN2 -->|"yes"| OK2["search with the chosen engine, 200"]
    R -.->|"limit or offset not a number"| E6["framework type mismatch, handler answers 400 request_error"]
```

### 8.4 `GET /recommendations` (miss, then hit)

```mermaid
sequenceDiagram
    participant C as "Client"
    participant RC as "RecommendationController"
    participant RS as "RecommendationService"
    participant CS as "CatalogStore"
    participant CA as "RecommendationCache"
    C->>RC: GET /recommendations?customerId=1&limit=10&session=demo
    RC->>RC: check limit 1..50 and session pattern
    RC->>RS: recommend(1, 10, "demo")
    RS->>CS: snapshot() and customer(1)
    RS->>RS: key = version, customer, limit, session joined by bars
    RS->>CA: get(key)
    CA-->>RS: empty (miss counted)
    RS->>RS: topBooks: score every book, bounded min-heap of 10
    RS->>CA: put(key, version, books, padding array)
    RS-->>RC: Recommendation cacheHit false
    RC-->>C: 200 JSON
    C->>RC: the same request again
    RC->>RS: recommend(1, 10, "demo")
    RS->>CA: get(key)
    CA-->>RS: entry (hit counted, entry becomes most recently used)
    RS-->>RC: Recommendation cacheHit true, same items
```

A customer id outside the fixture raises `ApiException(404, "customer_not_found")` before the cache is touched.

### 8.5 `POST /admin/import`

```mermaid
sequenceDiagram
    participant C as "Client (curl with header from stdin)"
    participant AC as "AdminController"
    participant AA as "AdminAuth"
    participant ST as "CatalogStore (synchronized)"
    participant CI as "CsvImporter"
    participant SN as "CatalogSnapshot"
    C->>AC: POST /admin/import, X-Admin-Token, Content-Type text/csv, body
    AC->>AA: require(token)
    AA-->>AC: 503 or 401 as ApiException, or return
    AC->>AC: media type must be text/csv, else 415
    AC->>AC: readNBytes(5 MiB + 1), more than 5 MiB gives 413
    AC->>AC: strict UTF-8 decode, invalid bytes give 400 invalid_csv
    AC->>ST: importCsv(text)
    ST->>CI: parse(text, base snapshot)
    CI-->>ST: Outcome accepted, rejected, errors, or IllegalArgumentException
    alt nothing accepted
        ST-->>AC: ImportReport accepted 0, version unchanged
    else some accepted
        ST->>ST: catalogue ceiling check
        ST->>SN: new CatalogSnapshot(version + 1, old books + accepted)
        ST->>ST: volatile write publishes the new snapshot
        ST-->>AC: ImportReport with the new total
    end
    AC->>AC: log one INFO line with bytes and report
    AC-->>C: 200 JSON, or 400 invalid_csv for IllegalArgumentException
```

### 8.6 Lab contention (`GET /lab/contend`)

Eight callers arrive together. One thread enters `synchronized (LOCK)` and sleeps `holdMs`; the other seven are BLOCKED on the
monitor, visible in `jcmd PID Thread.print` as `waiting to lock <address>` with the owner's stack inside
`LabController.contend`. Throughput is bounded by `1 / holdMs` per second regardless of thread count.

### 8.7 Error handling flow (all endpoints)

```mermaid
flowchart TD
    X["Exception leaves a controller method or the dispatcher"] --> T1{"Type"}
    T1 -->|"ApiException"| H1["handleApi: status, code, message of the exception"]
    T1 -->|"standard MVC exception: 404 no resource, 400 type mismatch or missing parameter, 405, 415 and others"| H2["inherited handler builds the response, handleExceptionInternal replaces the body with ApiError request_error and the reason phrase"]
    T1 -->|"anything else, including IOException and RuntimeException"| H3["handleUnexpected: log SEVERE with stack trace, answer 500 internal_error"]
    H1 --> B["ApiError JSON, no stack trace, no class name"]
    H2 --> B
    H3 --> B
```

### 8.8 Tool and script flow

```mermaid
flowchart LR
    SC["scenarios/S01-NN.sh"] --> RS["scripts/start.sh and stop.sh"]
    SC --> LD["scripts/load.sh"]
    SC --> OT["gc-compare.sh, oom-drill.sh, lookup-bench.sh, thread-dump.sh, jfr-hotspots.sh"]
    RUN["scripts/run-scenario.sh"] --> SC
    RS --> LIB["scripts/lib.sh"]
    LD --> LIB
    OT --> LIB
    LD --> LG["java LoadGenerator"]
    OT --> GW["java GcWorkload, OomDrill, LookupBenchmark"]
    RS --> APP["java -jar target/booknest.jar"]
    LIB --> MVN["scripts/_mvn.sh builds jar or classes once"]
```

---

## 9. Concurrency

### 9.1 Inventory of shared mutable state

Everything not listed here is immutable (records, `CatalogSnapshot`, the customer list and map, `SearchEngines`, `AdminAuth`'s
token array which is never modified, the controllers' final fields).

| State | Class | Guard | Readers | Writers |
|---|---|---|---|---|
| `volatile CatalogSnapshot snapshot` | `CatalogStore` | volatile for visibility; `synchronized importCsv` for writer exclusion | every request thread, lock-free | `importCsv`, one at a time |
| `LinkedHashMap map`, counters `hits`, `misses`, `evictions` | `BoundedRecommendationCache` | the instance monitor (every method `synchronized`) | request threads, stats endpoint | `put`, `get` (reorders), `clear` |
| `HashMap map`, counters `hits`, `misses` | `LeakyRecommendationCache` | the instance monitor | same | same |
| `static final Object LOCK` | `LabController` | it IS the lock under test | `/lab/contend` callers | n/a |
| `static volatile long sink` | `LabController` | volatile | none | `allocate`, `cpu` (last writer wins, value irrelevant) |
| `AtomicLong sent, timeouts, connectionErrors, dropped`; `ConcurrentHashMap statuses` | `LoadGenerator` | atomics and a concurrent map | report at the end | worker threads |
| `long[] data`, `int size` | `LoadGenerator.LatencyRecorder` | `synchronized` methods | `sortedCopy` after the run | workers through `add` |
| `Object[] liveArray` | `GcWorkload` | `synchronized (liveArray)` around replacement | none after set-up | workers |
| `long[][] histograms` | `GcWorkload` | one row per worker thread (no sharing) merged after `join` | main thread after `join` | owner thread only |
| `AtomicLong ops, sink` | `GcWorkload` | atomics, updated once per worker at the end | main | workers |

### 9.2 The Java Memory Model argument for lock-free reads

`CatalogSnapshot` has only `final` fields assigned in its constructor, and the constructor does not let `this` escape. The writer
builds the object completely, then performs `snapshot = next` (a volatile write). A reader performs `snapshot` (a volatile read).
The volatile write happens-before every subsequent volatile read of the same variable that observes it, and everything the writer
did before the write (constructing the snapshot, filling the maps and arrays) happens-before the reader's subsequent actions. The
internal `HashMap`s and `int[]` arrays are never modified after construction, which is what makes reading them without
synchronisation safe: concurrent reads of an unmodified `HashMap` are safe, concurrent modification would not be. The unmodifiable
wrappers add no synchronisation and none is needed.

A reader uses ONE snapshot per request. `BookController.search` reads it once and passes it to the engine;
`RecommendationService.recommend` reads it once and uses it for the key, the computation and the cache entry. Re-reading the volatile
field mid-request would make the version in the response inconsistent with the data.

### 9.3 Writers

`importCsv` is `synchronized` on the store instance. Reason: two concurrent imports that both read the same `base` would each build a
snapshot from it, and the second volatile write would silently discard the first import's books. Holding the monitor from the read of
`base` to the volatile write makes import a serialised read-modify-write. Properties:

- The critical section includes CSV parsing, validation and the index rebuild: O(body) plus O(total books). At 10,000 books this is
  a small fraction of a second (ESTIMATE); at 200,000 books it may take noticeably longer. Only other imports wait; readers never
  take this monitor.
- Failure leaves the store untouched, because every throw precedes the volatile write.
- Admin imports are rare and token-protected; a long critical section is the accepted price for a simple correctness argument.

### 9.4 Race scenarios and outcomes

| Scenario | Outcome | Why |
|---|---|---|
| Search during an import | the search sees the old catalogue completely (it holds the old reference) | immutable snapshot, reference replaced atomically |
| Two imports at once | the second waits, then builds on the first's result; ids and versions are consecutive | `synchronized` |
| Import while a recommendation request is between `store.snapshot()` and `cache.put` | the response and the cache entry carry the old version; the next request (new version) uses a different key | version is part of the key and the snapshot is read once |
| Two identical recommendation misses at once | both compute, both put identical entries; one `put` replaces the other | no check-then-act atomicity: duplicate work only (no stampede protection) |
| Concurrent cache `put`s beyond the bound | size never exceeds `maxEntries` while the lock is free | one lock, eviction inside `put`; asserted by `concurrentPutsNeverExceedTheBound` |
| `clear` during traffic | counters and entries reset together | same lock; a concurrent `get` sees either the old or the empty state |
| `stats()` read during writes | consistent tuple of counters and size | same lock |
| Admin `cache/clear` during an import | independent: different objects | no shared lock |
| Many readers on one `HashMap` of a snapshot | safe | no writer exists for a published snapshot |
| Stale cache entries after an import | never served for the new version (different key) but stay until evicted | version in the key |

### 9.5 Cache concurrency in detail

Both caches serialise every operation on one monitor. For the bounded cache that is mandatory, not just convenient: access-ordered
`LinkedHashMap.get` mutates the linked list. The counters are plain `long` fields read and written only inside the monitor, which is
why they are not atomic. The critical sections are constant time, so the hold time is small; with hundreds of platform threads the
monitor still serialises all cache traffic (a ceiling on cache throughput of the order of the reciprocal of the hold time, ESTIMATE
tens of millions of operations per second, far above what a laptop load generator can offer). The alternatives, striping and a
concurrent cache library, are compared in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).

The service layer does `get`, then compute, then `put` as three separate steps: a classic check-then-act. It is correct because the
computation is deterministic for a given key and version. It is not efficient under a stampede (many concurrent identical misses
all compute); request coalescing is a later-week topic.

### 9.6 Request threading model

Tomcat runs each request on one pool thread (maximum 200 by default) or on a virtual thread when
`spring.threads.virtual.enabled=true`. Controllers, services and stores are singletons without per-request state: no field is
written during request handling except the cache and `sink`. No `ThreadLocal`, no request-scoped bean, no `@Async`. All parameters
flow through method arguments.

### 9.7 Virtual threads and `synchronized` (Java 21)

What changes with `--vthreads`: the executor that runs request handlers creates a virtual thread per request instead of borrowing
from a bounded platform pool. CPU-bound handlers (`/lab/cpu`, linear search, recommendation misses) gain nothing: the number of cores
is the limit, and more runnable threads only add scheduling work. Blocking handlers (there are none in the product paths) would gain.

Pinning: on Java 21 a virtual thread that blocks while holding a monitor (inside `synchronized`) cannot unmount from its carrier
thread. `LabController.contend` does exactly that (`Thread.sleep` inside `synchronized (LOCK)`), so under virtual threads each
sleeping caller occupies a carrier; the number of carriers defaults to the number of available processors. The product paths are not
affected: the cache monitors are held only for non-blocking constant-time work, and `CatalogStore.importCsv` does not block on I/O
inside its monitor. This is PREDICTED from the code and the JDK 21 rules and is not measured (see
[18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) and check C-16 for the property name). Later JDK releases changed the
pinning rules; do not generalise beyond Java 21.

### 9.8 Concurrency in the tools and the tests

- `LoadGenerator` closed model: platform threads sharing an `AtomicLong` sequence, one `HttpClient`, a synchronised recorder. Open
  model: one scheduler thread plus virtual threads limited by a `Semaphore`; `finally` always releases the permit.
- `GcWorkload`: per-thread histograms avoid contention in the measured loop; the `liveArray` lock is taken once per about 1,000 operations.
- `RecommendationCacheTest.concurrentPutsNeverExceedTheBound` uses a fixed pool of 4 threads released together by a `CountDownLatch`
  (a start barrier, not a sleep), 2,000 puts each, checks `stats().size()` after every put and `get(60, SECONDS)` on each future.
- No test relies on `Thread.sleep` for ordering.

### 9.9 What is deliberately absent

No `ReadWriteLock` (readers need no lock at all), no `ConcurrentHashMap` or striping in the caches, no lock-free structures, no
executor of our own in the service, no timeouts in the service (Tomcat's connection timeouts apply), no rate limiting, no
backpressure beyond Tomcat's `accept-count` and `max-connections`. These are discussed as scaling steps in
[03-ARCHITECTURE.md](03-ARCHITECTURE.md) and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

---

## 10. Exception handling

### 10.1 Principles in this code

1. One error body shape (`ApiError`), one place that builds it (`ApiExceptionHandler`).
2. Expected client mistakes are `ApiException`s with a stable code; they are not logged (they are not server faults).
3. Domain validation uses `IllegalArgumentException` inside the domain (`SearchQuery`, `CsvImporter`, `CatalogStore`) and the
   controller converts it to an `ApiException` at the boundary, so the domain does not depend on HTTP.
4. Anything unexpected is logged with its stack trace server-side and answered with a generic 500.
5. Misconfiguration fails fast at start-up with `IllegalArgumentException` or `IllegalStateException`.
6. Messages never include internal detail: no class names, no paths, no stack traces (asserted by a test).

### 10.2 Error codes

| `error` | Status | Raised by | Trigger |
|---|---|---|---|
| `invalid_parameter` | 400 | `BookController`, `RecommendationController`, `LabController` | query too long, unknown genre, limit or offset out of range, bad engine, session pattern, lab caps |
| `book_not_found` | 404 | `BookController.byId` | no book with that id |
| `customer_not_found` | 404 | `RecommendationService` | unknown customer id |
| `admin_disabled` | 503 | `AdminAuth` | no admin token configured |
| `unauthorized` | 401 | `AdminAuth` | missing or wrong `X-Admin-Token` |
| `unsupported_media_type` | 415 | `AdminController` | `Content-Type` not exactly `text/csv` |
| `payload_too_large` | 413 | `AdminController` | body larger than 5 MiB |
| `invalid_csv` | 400 | `AdminController` (wrapping `IllegalArgumentException`, or a strict-UTF-8 decode failure) | body is not valid UTF-8, bad header, unterminated quote, more than 50,000 rows, catalogue ceiling |
| `interrupted` | 503 | `LabController.contend` | thread interrupted while holding the monitor |
| `request_error` | 400, 404, 405, 415 and others | framework handlers, body replaced by `handleExceptionInternal` | unparsable number, missing required parameter, unknown path, wrong method, unsupported media type on a mapped endpoint |
| `internal_error` | 500 | `handleUnexpected` | any other exception |

### 10.3 Status matrix by endpoint

| Endpoint | 200 | 400 | 401 | 404 | 405 | 413 | 415 | 500 | 503 |
|---|---|---|---|---|---|---|---|---|---|
| `GET /books` | yes | yes | | | | | | yes | |
| `GET /books/{id}` | yes | yes (non-numeric id) | | yes | | | | yes | |
| `GET /recommendations` | yes | yes | | yes (customer) | | | | yes | |
| `GET /cache/stats` | yes | | | | | | | yes | |
| `POST /admin/import` | yes | yes | yes | | | yes | yes | yes (stream failure) | yes |
| `POST /admin/cache/clear` | yes | | yes | | | | | yes | yes |
| `GET /lab/*` (lab on) | yes | yes | | | | | | yes | yes (interrupt) |
| `GET /lab/*` (lab off) | | | | yes | | | | | |
| any path, wrong method | | | | | yes | | | | |
| `GET /actuator/health`, `/actuator/metrics` | yes | | | | | | | | |
| other actuator paths | | | | yes | | | | | |

### 10.4 Where exceptions originate and where they are caught

| Origin | Type | Caught in | Result |
|---|---|---|---|
| `SearchQuery` compact constructor | `IllegalArgumentException` | `BookController.search` (try/catch) | 400 `invalid_parameter` |
| `CsvImporter.parse`, `records`, `CatalogStore.importCsv` | `IllegalArgumentException` | `AdminController.importCsv` (try/catch) | 400 `invalid_csv` |
| strict UTF-8 decoder in `AdminController.importCsv` | `CharacterCodingException` | `AdminController.importCsv` (try/catch) | 400 `invalid_csv`, "body is not valid UTF-8" |
| `Genre.parse` returns empty | none | `BookController` turns empty into `ApiException` | 400 |
| Spring argument binding | `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException` | `ResponseEntityExceptionHandler` path | 400 `request_error` |
| Unknown path or method | `NoResourceFoundException`, `HttpRequestMethodNotSupportedException` | same | 404 or 405 `request_error` |
| Any `ApiException` | | `handleApi` | status and code of the exception |
| `IOException` from `getInputStream` | `IOException` | `handleUnexpected` (the controller method declares `throws IOException`) | 500 `internal_error` |
| `OutOfMemoryError` and other `Error`s | `Error` | not caught by `Exception` handlers | handled by the servlet container and the JVM; see S01-08 |

### 10.5 Fail-fast at start-up

`CatalogStore`, `CacheConfig`, `RecommendationService` and `BoundedRecommendationCache` validate their configuration in
constructors; a violation prevents the application context from starting (section 8.1). The leaky cache has a second guard in
`start.sh`.

### 10.6 Tools: exit codes and messages

Each tool prints `error: <message>` and a usage line to standard error and exits with status 2 on a usage or range error (`Cli`
throws `IllegalArgumentException`). `GcWorkload` also exits 2 when the live set exceeds 80 percent of the heap. A normal run exits
0 even when the measured system misbehaved (for example `LoadGenerator` with many errors): the caller reads the printed counters. I/O
failures in `SeedCsv` propagate as uncaught exceptions with exit status 1. `OomDrill` catches `OutOfMemoryError` deliberately and
exits 0.

### 10.7 Scripts: error discipline

- Every script starts with `set -euo pipefail`; `lib.sh` provides `die` (message on standard error, exit 1) and `need_cmd`.
- Scripts that start the application install an `EXIT` trap that runs `stop.sh`, so a failing assertion or an interrupt does not leave
  a JVM running; `S01-05` also kills the background load generator.
- Assertions never abort the script: `pass` and `fail` count, and `finish_assertions` returns non-zero when any failed, so a scenario
  reports every failure rather than the first.
- Exit status of a scenario: 0 only when every assertion passed and at least one was made.
- Pipelines through `tee` keep the producer's status because of `pipefail` and the `|| status=$?` capture at the end of each scenario.
  Limitation (OPEN, observation O-15): the scenario body is a `{ ... } 2>&1 | tee FILE || status=$?` group, and bash ignores
  `set -e` inside a command list that is the left-hand side of `||`. A failing command inside the group therefore does NOT stop the
  scenario. The review round added an explicit guard to every `scripts/start.sh` call (`|| { echo "start.sh failed"; exit 1; }`), the
  command whose failure would make every later assertion meaningless; other commands inside the group still rely on assertions, not on
  `set -e`.

### 10.8 Logging policy

Server faults are logged once, at the point where they become a 500 (`handleUnexpected`, level SEVERE, with the stack trace).
Administrative actions are logged at INFO by `AdminController` (import with size and report, cache clear); the admin token is never
logged. Client errors are not logged. Logging uses `java.util.logging`; Boot bridges it to its logging system (UNVERIFIED on Boot 4,
verify that the lines reach `.run/logs/booknest.log`).

---

## 11. Scripts

All scripts are bash for macOS bash 3.2 (no associative arrays, no `${var,,}`, no `mapfile`; check C-09), contain no secret, never
use `sudo`, never use `pkill` or `killall`, and are meant to be run with `bash scripts/NAME.sh` from `week-01`. Full flag tables are in
[07-CONFIGURATION.md](07-CONFIGURATION.md) section 6; operational use is in [08-RUNBOOK.md](08-RUNBOOK.md).

### 11.1 `lib.sh` (sourced, 285 lines)

Guarded against double loading (`BOOKNEST_LIB_LOADED`). Computes `LIB_DIR`, `PROJECT_DIR`, `RUN_DIR`, zero-initialises `PASS_COUNT` and
`FAIL_COUNT`, loads `.env`, and defines `BASE_URL`.

| Function | Behaviour |
|---|---|
| `log`, `die`, `need_cmd` | message to standard error with the `[booknest]` prefix; `die` exits 1; `need_cmd` checks `command -v` |
| `is_int` | strict (FIXED in the review round; before, it also accepted `1-2`): true only for one or more digits with an optional single leading `-`; empty, a lone dash, any other character and a dash after the first position are rejected |
| `load_env_file` | reads `$PROJECT_DIR/.env` line by line; skips blanks, comments and lines without `=`; accepts only the six `ENV_KEYS`; strips one pair of double quotes; ignores values with characters outside `[A-Za-z0-9._-]`; exports a key only when it is currently empty (the first occurrence wins, and an existing environment variable wins over the file) |
| `require_java21` | parses the first line of `java -version` for the major version and dies unless it is 21 |
| `app_pid` | prints the pid from `.run/booknest.pid` and returns 0 only when the file holds digits and `kill -0` succeeds |
| `admin_token` | prints `.run/admin-token` or dies with a hint |
| `curl_with_token TOKEN args` | a `printf` of a `header = "X-Admin-Token: TOKEN"` line piped into `curl -K - args`: curl reads its configuration from standard input, so the token never appears in the argument list |
| `http_status URL [seconds]` | prints the status code or `000` on connection failure |
| `wait_ready N` | polls `/actuator/health` once a second for N seconds, success when the body contains `"status":"UP"`. FIXED in the review round: each iteration first checks `app_pid`, and returns 1 at once when the JVM has already died (bad option, port clash) instead of waiting out the full N seconds |
| `api_get URL` | `curl -fsS` with a 20 s limit (non-2xx fails) |
| `json_num JSON FIELD` | first integer after `"FIELD":`, via `awk` (no `jq` dependency) |
| `kv TEXT KEY` | value of the first whitespace-separated `KEY=value` token |
| `pass`, `fail`, `assert_eq`, `assert_ge`, `assert_le`, `assert_lt`, `assert_float_ge`, `assert_contains`, `assert_file_contains`, `assert_status` | counters and `PASS` or `FAIL` lines; `assert_lt description limit actual` asserts `actual < limit`; the regex asserts use `grep -Eq` |
| `finish_assertions` | prints `ASSERTIONS: pass=N fail=M` and `RESULT: PASS` (returns 0, requires at least one pass and no fail) or `RESULT: FAIL` (returns 1) |
| `result_file NAME` | creates `.run/results` and prints a timestamped path; NAME is restricted to `[A-Za-z0-9_-]` |
| `heap_used_mib` | forces a collection with `jcmd PID GC.run` when possible, sleeps a second, reads `jvm.memory.used?tag=area:heap` from the actuator and extracts the value with `sed`, printing whole MiB (prints nothing when the metric cannot be read; check C-06) |
| `warn_if_stale ARTEFACT` | warns when any file under `src/` or `pom.xml` is newer than the artefact |
| `ensure_jar` | builds `target/booknest.jar` with `_mvn.sh -q -DskipTests package` when missing, then warns when stale |
| `ensure_classes` | compiles when the `LoadGenerator.class` marker is missing, then warns when stale |
| `run_load ARGS` | `ensure_classes` then `java -cp target/classes com.senior.booknest.lab.LoadGenerator ARGS` in the project directory |

### 11.2 `_mvn.sh` (21 lines)

Changes into the project directory, runs `bash ./mvnw` when a wrapper exists, otherwise `mvn` from `PATH` (error when absent), always with
the caller's arguments. States which one it used on standard error.

### 11.3 `start.sh` (129 lines)

Argument parsing with `case`, validation by regular expressions (`--heap` is 1 to 5 digits followed by `m`, `M`, `g` or `G`, so `512m`, `2g` and
`2048M` are valid and `2.5g` or `g` are not; `--port` 1024 to 65535; `--seed-books` at most 200,000; `--jfr` and `--gc-log` restricted to
`.run/FILE` without `..`), `--leaky` requires `--lab`. Then: `require_java21`, `need_cmd curl`, create
`.run/logs`, refuse when a live pid exists, remove a stale pid file, refuse when the port answers HTTP, `ensure_jar`, generate a token
(`openssl rand -hex 24`, falling back to `od` on `/dev/urandom`), write it with mode 600 (and `umask 077` for the whole script), assemble
JVM options and program arguments as bash arrays, `cd` into the project, start `java` in the background with `nohup`, output appended
to `.run/logs/booknest.log`, standard input from `/dev/null` and the token only in the environment of that one command, write the pid,
`unset TOKEN`, then `wait_ready 90`. Success prints the ready line and exits 0; failure prints the last 20 log lines, runs `stop.sh`
and exits 1. Because `wait_ready` now returns 1 as soon as the recorded JVM is gone (observation O-07, FIXED), an immediately dying JVM
fails the script within about a second rather than after 90 seconds; a JVM that stays alive but never becomes healthy still takes the full
90 seconds. `--port N` applies to this one run only (observation O-08, OPEN): the value is passed to the JVM as `--server.port` and used for
the readiness probe, but it is not stored anywhere, so `health.sh`, `seed.sh`, `load.sh` and the scenarios, which derive `BASE_URL` from
`BOOKNEST_PORT` (default 20101), would still talk to port 20101.

### 11.4 `stop.sh` (49 lines)

Idempotent. No pid file: `not running`, exit 0. Invalid pid content: remove the file, exit 0. Dead pid: remove the stale file, exit 0.
Live pid whose command line (from `ps -p PID -o command=`) does not contain `booknest.jar`: remove the file and refuse to signal (guards
against pid reuse after a reboot). Otherwise SIGTERM, poll up to 25 seconds, then SIGKILL, poll up to 5 seconds, remove the pid file.

### 11.5 `health.sh` (22 lines)

Prints the base URL, the health body, the cache statistics and a sample search; exits 1 with `UNHEALTHY` when health lacks
`"status":"UP"` or the sample search lacks `"total":`; prints `HEALTHY` otherwise.

### 11.6 `seed.sh` (56 lines)

Flags `--export [DIR]` and `--import`. Validates DIR (letters, digits, `. _ / -`, relative, no `..`). Requires Java 21, curl and the
compiled classes. Runs `SeedCsv --out DIR --extra 100` when exporting or when the extra file is missing. For `--import`, reads the token
with `TOKEN="$(admin_token)"` on its own line (FIXED in the review round: a failure of `admin_token` inside a command substitution that is an
argument of another command is not caught by `set -e`, so the token now has its own assignment line), dies when the token is empty, then posts `DIR/extra-books.csv` with
`Content-Type: text/csv` through `curl_with_token "$TOKEN"` using `curl --fail-with-body`, so an HTTP error status makes the script fail
and still prints the error body.

### 11.7 `test.sh` (23 lines)

Requires Java 21, then unsets EVERY variable whose name starts with `BOOKNEST_` (`compgen -v BOOKNEST_`) before running Maven (FIXED in the
review round, observation O-09): Spring reads the process environment through relaxed binding, so a `BOOKNEST_*` value from `.env` (loaded by
`lib.sh`) or exported by the caller would silently change the packaged defaults the tests assume (for example the 503 admin test). Then it
creates a result file, runs `_mvn.sh test` piped through `tee`, captures the pipeline status, prints the Surefire summary lines and
`maven_exit_status=N`, exits with Maven's status.

### 11.8 `run-scenario.sh` (61 lines)

`list` prints id and title (the title is read from the `# Title` line of each scenario header), `all` runs every `S01-NN.sh` in order,
stops any leftover instance between scenarios and prints a PASS or FAIL table with `failed=N`, and an id runs one scenario after
validating it against `^S01-(0[1-9]|10)$`.

### 11.9 `load.sh` (18 lines)

Help text, then `run_load "$@"`: a thin wrapper over `LoadGenerator`.

### 11.10 `gc-compare.sh` (84 lines)

Validates `--seconds` (5..300), `--heap` (1 to 4 digits followed by `m`, `M`, `g` or `G`, so `512m` and `1g` are valid), `--live-mb` (0..2048), `--threads` (1..8); runs `GcWorkload` once under `-XX:+UseG1GC` and once under
`-XX:+UseZGC -XX:+ZGenerational` with the same `-Xms/-Xmx`, writing a GC log and a result file for each; prints both results, a
side-by-side table of six keys (`ops`, `ops_per_sec`, `op_latency_p99_upper_bound_us`, `op_latency_max_upper_bound_us`,
`gc_pause_count`, `gc_pause_total_ms`) plus the number of lines containing `Pause` and ending in a millisecond figure in each log, and machine-readable lines
(`g1_ops`, `zgc_ops`, `g1_pause_log_lines`, `zgc_pause_log_lines`, `g1_log_ok`, `zgc_log_ok`). The `_log_ok` flags check that the GC log
announces the intended collector (`Using G1`, `Using (The )?Z`). It never declares a winner.

### 11.11 `lookup-bench.sh` (12 lines)

`ensure_classes`, then `exec java -cp target/classes com.senior.booknest.lab.LookupBenchmark "$@"`.

### 11.12 `oom-drill.sh` (63 lines)

Creates `.run/oom-drill`, removes old dumps, runs `OomDrill` in `-Xms64m -Xmx64m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError
-XX:HeapDumpPath=.run/oom-drill`, prints the output and `jvm_exit_status`, reports `heap_dump=PATH size_bytes=N` or `heap_dump=none`,
then (unless `--no-guard-check`) runs the `--guard` variant (also `-Xms64m -Xmx64m`, no heap-dump flags) and prefixes its lines with `guard_`
(lines that already start with `guard_` are left alone, so the keys are `guard_max_heap_mib`, `guard_budget_mib`, `guard_stopped`,
`guard_retained_mib`, `guard_oom_caught`), then prints `guard_jvm_exit_status`. Output keys of the whole script: `max_heap_mib`,
`oom_caught`, `retained_mib`, `jvm_alive_after_oom`, `jvm_exit_status`, `heap_dump`, the `guard_*` keys, `drill_checks`. Checks: `oom_caught=true`
present, a dump exists, exit status 0, then for the guard run `oom_caught=false` (matched on the raw output), `guard_stopped=true` and exit
status 0. Prints `drill_checks=PASS` or `FAIL` and the reminder to delete the dump. With the 256 KiB blocks the default drill is expected
(PREDICTED) to retain a figure below the 64 MiB heap; the guard run is expected to retain 16 MiB (a quarter of 64 MiB).

### 11.13 `jfr-hotspots.sh` (78 lines)

Modes `cpu` (events `jdk.ExecutionSample`), `alloc` (`jdk.ObjectAllocationSample`), `summary` (`jfr summary`). For the first two it runs
`jfr print --stack-depth 64 --events EVENT FILE` into a temporary file (FIXED in the review round: the flag was added so that frames below the
default depth cut, such as `LinearBookSearch.search` or `Tokens.of`, still appear in the inclusive view), counts events (`execution_samples=N` or `allocation_samples=N`), and runs one
`awk` program over the text: for each `stackTrace = [` block it records the first frame (self) and every distinct frame starting with
`com.senior.booknest.` (inclusive), then prints the top 15 of each. The text layout of `jfr print` is parsed, which is JDK-version
dependent (UNVERIFIED, check C-05), and stack depth is limited to 64 frames by `--stack-depth 64` (observation O-03, FIXED; samples
deeper than 64 frames are still truncated at the leaf-most 64).

### 11.14 `thread-dump.sh` (44 lines)

Takes an optional pid and `--json`; defaults to the pid file; validates digits; requires `jcmd`; writes `jcmd PID Thread.print` to
`.run/dumps/threads-TIMESTAMP.txt`, optionally also the JSON dump (which lists virtual threads). `--json` is allowed ONLY for the BookNest
process recorded in `.run/booknest.pid` (FIXED in the review round): the JVM resolves the relative output path `.run/dumps/...json`
against its own working directory, which is the project directory only for a JVM that `start.sh` launched, so for any other pid the script
now dies instead of writing into an unknown directory. It prints
`thread_dump_file`, `blocked_threads`, `runnable_threads`, `waiting_threads` (counts of the corresponding `java.lang.Thread.State` lines).

### 11.15 `reset.sh` (30 lines)

Destructive and opt-in: refuses without `--yes`; refuses when `.run` is a symbolic link or when its real path (`pwd -P`) is not exactly
`<project real path>/.run`; runs `stop.sh`; `rm -rf -- "$REAL"`.

---

## 12. Scenarios

Ten scenario scripts and one fixture. Business context, fault injection, evidence and pass or fail criteria are in
[09-SCENARIOS.md](09-SCENARIOS.md); this section explains how the files are built and what they assert.

### 12.1 Common skeleton

Every scenario file has the same shape:

1. A header comment block with fixed keys: Scenario ID, Title (read by `run-scenario.sh`), Business impact, Prerequisites, Working
   directory, Configuration key to change, Predicted symptoms (PREDICTED, never measured), Diagnostic hypotheses, Fix, Rollback,
   Cleanup, Production adaptation.
2. `set -euo pipefail`, `cd` to the project root (derived from the script location), `. scripts/lib.sh`.
3. Prerequisite checks (`require_java21`, `need_cmd curl`, and `jcmd` for S01-05).
4. A result file from `result_file S01-NN`.
5. An `EXIT` trap that stops the application (and the background load in S01-05).
6. A braced command group piped through `tee "$OUT"` (with `status` captured by `|| status=$?`) containing the steps, an `== Assertions ==` section using the helpers of `lib.sh`, and
   `finish_assertions` as the last command; `exit "$status"`.

Because the assertions never abort, a failing run lists every failed expectation. The predicted thresholds are written into the
assertion text (`PREDICTED`).

### 12.2 The scenarios

| Scenario | Starts | Workload and tools | Assertions (predicted count) | What a PASS shows |
|---|---|---|---|---|
| `S01-01.sh` leaky vs bounded cache | `start.sh --heap 512m --lab --leaky`, then `start.sh --heap 512m` | `load.sh` on `/recommendations?customerId={c}&session=<phase>-{n}`, 4 users, 3,000 requests; `/cache/stats`; `heap_used_mib` | 6: no failed requests in both phases; leaky size at least 2,900; bounded size at most 500; bounded evictions at least 2,400; leaky heap exceeds bounded heap by at least 50 MiB (or a failure when the heap could not be measured) | an unbounded cache grows with the number of distinct sessions and retains memory after a forced GC; the bounded cache holds at its limit |
| `S01-02.sh` allocation pressure | `start.sh --heap 256m --lab --gc-log .run/logs/gc-s0102.log` | light phase `/lab/allocate?kb=64&count=10`, 1 user, 200 requests; heavy phase `kb=256&count=200`, 4 users, 400 requests; counts `Pause Young` lines in the log; heap after GC | 3: no failed requests in both phases; heavy-phase young collections at least the light-phase count | allocation rate drives collection frequency; the live heap stays small because nothing is retained |
| `S01-03.sh` G1 vs generational ZGC | none (no service) | `gc-compare.sh --seconds 10 --heap 512m --live-mb 128 --threads 2` | 4: G1 operations at least 1; ZGC operations at least 1; the G1 log names G1; the ZGC log names Z | both collectors ran the same workload under the same heap; no winner is asserted |
| `S01-04.sh` linear vs indexed with JFR | `start.sh --heap 512m --lab --jfr .run/logs/s0104.jfr` | closed load, 4 users, 10 s after 2 s warm-up on `/books?q=garden+river&limit=20&engine=linear` then `engine=indexed`; one request per engine for the totals; `jfr-hotspots.sh cpu` after stopping | 6: identical totals; no failed requests for either engine; indexed throughput at least linear throughput; at least one execution sample; the report mentions `LinearBookSearch.search` | the engines agree, the index is not slower, and the profiler points at the linear scan |
| `S01-05.sh` thread dump | `start.sh --heap 512m --lab` | background load, 8 users for 8 s on `/lab/contend?holdMs=150`; after 3 s `thread-dump.sh`; prints the first BLOCKED stack excerpt | 2: at least one BLOCKED thread; the dump file contains `LabController` | threads queue on one monitor and the dump shows it |
| `S01-06.sh` JFR allocation | `start.sh --heap 512m --lab --jfr .run/logs/s0106.jfr` | closed load, 4 users, 8 s after 1 s warm-up on `/lab/allocate?kb=128&count=100`; `jfr-hotspots.sh summary` and `alloc` | 4: the recording file exists; no failed requests; at least one allocation sample; the report mentions `LabController.allocate` | a recording attributes allocation to the responsible method |
| `S01-07.sh` search equivalence over HTTP | `start.sh --heap 512m --lab` | 14 queries, each sent with `engine=linear` and `engine=indexed`; compares the `total` and the ordered list of `"id":N` values | 56 (four per query): the linear total is numeric, the indexed total is numeric, totals are equal, ordered ids are equal | the equivalence property holds through the full HTTP stack including paging and genre filters; the numeric checks (added in the review round) stop two EMPTY totals from "agreeing" by accident |
| `S01-08.sh` controlled OOM | none (calls `oom-drill.sh`) | the 64 MiB drill and the guard variant | 8: `oom_caught` true; retained at least 10 MiB; retained at most 63 MiB; drill JVM exit 0; a heap dump file exists; guard run `oom_caught` false; guard stopped itself; the script's own checks pass | a caught OutOfMemoryError leaves the JVM alive and produces a dump; a memory budget avoids the error |
| `S01-09.sh` ArrayList vs HashMap | none (calls `lookup-bench.sh`) | default 10,000 books, 2,000 lookups, 5 rounds | 3: HashMap mean below scan mean; indexed ArrayList access below scan mean; a checksum was printed | key lookup in a map beats a scan; positional access in a list is also cheap |
| `S01-10.sh` CSV import | `start.sh --heap 512m` | six calls: fixture import twice, wrong content type, wrong token, no token, bad header, then a search | 12: accepted 4, rejected 6, total 10,004; second import accepted 0, rejected 10, total unchanged; statuses 415, 401, 401, 400; search finds exactly 1 match and names `FX-003` | validation, idempotence and access control hold |

Total predicted assertions: 6 + 3 + 4 + 6 + 2 + 4 + 56 + 8 + 3 + 12 = 104 (S01-07 grew from 28 to 56 when the numeric-total checks were added).
Every scenario that starts the application calls `bash scripts/start.sh ... || { echo "start.sh failed"; exit 1; }` (added in the review
round, see the O-15 limitation in section 10.7).

Implementation notes that matter when reading the scripts:

- S01-01 uses a function `run_phase LABEL FLAGS` that starts the service, runs the load, reads statistics and the heap, stops the service
  and leaves results in variables; the unique session label per request (`LABEL-{n}`) is the leak trigger. `--requests 3000` counts requests
  sent; `--duration 120` is a safety cap.
- S01-04 compares engines on one recording, so the samples of both runs mix; the inclusive-frame view (`APP` lines) is what shows
  `LinearBookSearch.search`.
- S01-05 starts the load in the background (`&`), sleeps 3 seconds so contention exists when the dump is taken, then waits for the load
  generator; the `EXIT` trap kills the background process if the script is interrupted.
- S01-07 feeds the query list through a here-document read with `while IFS= read -r query`; `ids_of` extracts `"id":N` with `grep -o` and
  guards the no-match case so `set -e` does not abort.
- S01-08 delegates entirely to `oom-drill.sh` and parses its key=value output with `kv`; it extracts the heap dump path with `sed`. The
  header text predicts 256 KiB blocks (ordinary objects, not humongous) and a retained figure inside the deliberately wide 10..63 MiB
  band; the guard run stops at a quarter of the heap. All of this is PREDICTED, not measured.
- S01-10 uses `curl_with_token` for every authenticated call and plain `curl` for the missing-token call; the fixture rows and their
  intended rejections are listed in the next section.

### 12.3 `fixtures/import-mixed.csv`

Header plus ten data rows, designed so that each rejection rule fires exactly once:

| Record | SKU | Intent | Outcome |
|---|---|---|---|
| 1 | FX-001 | valid, genre `SCIENCE` | accepted (id 10001) |
| 2 | FX-002 | valid, genre written in lower case (`fantasy`) | accepted (id 10002) |
| 3 | FX-003 | valid, title with commas in quotes (`Atlas of Ash, Salt and Glass`) | accepted (id 10003), the searchable record for `ash glass` |
| 4 | FX-004 | valid | accepted (id 10004) |
| 5 | FX-001 | duplicate within the file | rejected: `duplicate sku FX-001` |
| 6 | BN-000001 | duplicate of a seed SKU | rejected: `duplicate sku BN-000001` |
| 7 | FX-005 | unknown genre `POETRY` | rejected: `unknown genre` |
| 8 | FX-006 | rating 60 | rejected: `ratingTenths must be an integer 10-50` |
| 9 | FX-007 | six fields instead of seven | rejected: `expected 7 fields but found 6` |
| 10 | FX-008 | year 1200 | rejected: `year must be an integer 1450-2100` |

Expected first import: accepted 4, rejected 6, total 10,004 (PREDICTED from the code). A second import rejects all ten: the four
formerly valid rows are now duplicates and the six invalid rows are still invalid, so `rejected` is 10 and the version does not change.

---

## 13. Tests

Seven classes, 68 `@Test` methods (recounted from the sources: 7, 15, 8, 8, 9, 14, 7). Deterministic fixture data throughout, no sleeps, no
network beyond loopback, no mocking framework. The expected result of `scripts/test.sh` is `Tests run: 68, Failures: 0, Errors: 0,
Skipped: 0`, a PREDICTION (check C-03). The detailed catalogue with limitations and pending tests P-01 and following is in
[10-TESTING.md](10-TESTING.md).

### 13.1 What each test class asserts

| Class | Type | Tests | Production code exercised | Core assertions |
|---|---|---|---|---|
| `SyntheticDataTest` | unit | 7 | `SyntheticData`, `Tokens`, `Genre` | determinism, sizes, dense ids and SKU format, numeric ranges, genre coverage, negative counts, searchable text |
| `CsvImporterTest` | unit | 15 | `CsvImporter`, `CatalogStore`, `CatalogSnapshot` | happy path, header, quoting, BOM, CRLF, blank lines, trimming, each rejection message, duplicates, unterminated quote, error cap, row limit boundaries, version bump rules, catalogue ceiling |
| `SearchEquivalenceTest` | unit | 8 | `LinearBookSearch`, `IndexedBookSearch`, `SearchOrdering`, `SearchQuery` | identical results for many queries, genre filters and paging, expected matches, empty query, ordering rule, concatenated pages equal an independently sorted list, `intersect`, query validation |
| `RecommendationCacheTest` | unit and concurrency | 8 | `BoundedRecommendationCache`, `LeakyRecommendationCache`, `CacheConfig` | LRU eviction, recency refresh, statistics, clear, constructor guard, leak without bound, concurrent bound, configuration guard of the leaky baseline |
| `RecommendationServiceTest` | unit | 9 | `RecommendationService`, `CatalogStore`, `BoundedRecommendationCache` | miss then hit, key components, documented score and tie-break, score formula, unknown customer, import changes the key, limit, bounded cache under many sessions, padding range |
| `BookNestApiTest` | integration (full server, lab mode on) | 14 | controllers, exception handler, admin, lab controller | HTTP statuses and bodies for search, validation, lookup, recommendations, cache statistics, admin auth, import, media type and size limits, cache clear, lab caps, error bodies without internals |
| `SecureDefaultsApiTest` | integration (full server, packaged defaults) | 7 | `AdminAuth`, `LabController` absence, `BookController` override rule, actuator exposure, `server.address` | 503 when no token, 503 even with a token, lab 404, engine override 400, sensitive actuator paths 404, health UP, loopback binding |

### 13.2 `SyntheticDataTest` (7)

| Test | Assertion |
|---|---|
| `generationIsDeterministic` | `books(500)` equals `books(500)` and `customers(100)` equals `customers(100)` (record equality) |
| `producesTheSpecifiedFixtureSizes` | 10,000 books and 100 customers; zero counts give empty lists |
| `idsAreDenseFromOneAndSkusAreFormatted` | id equals index plus 1 and SKU equals `BN-%06d` for all 10,000 books; first `BN-000001`, last `BN-010000`; customer ids dense |
| `numericFieldsStayInTheirDocumentedRanges` | year 1950..2024, price 799..4998, rating 20..50 for every book |
| `everyGenreAppearsAndCustomersPreferDifferentGenres` | the first 1,000 books contain all eight genres; the 100 customers' favourites cover all eight; customer names not blank |
| `negativeCountsAreRejected` | `IllegalArgumentException` for `books(-1)` and `customers(-1)` |
| `titlesAndAuthorsHaveSearchableText` | for the first 1,000 books: title and author not blank, token list not empty; at least one book has both `of` and `the` |

### 13.3 `CsvImporterTest` (15)

Setup: a base snapshot of 20 books (next id 21, SKUs `BN-000001` to `BN-000020` taken).

| Test | Assertion |
|---|---|
| `acceptsValidRowsAndAssignsSequentialIds` | two rows accepted, ids 21 and 22, lower-case genre parsed to `SCIENCE`, no rejections |
| `rejectsAWrongOrMissingHeader` | `IllegalArgumentException` for a short header and for empty text |
| `honoursQuotedFieldsWithCommasAndDoubledQuotes` | title `Hello, World` and author `Doe, "Jo"` parsed correctly |
| `ignoresALeadingByteOrderMark` | a BOM before the header is ignored, one row accepted |
| `acceptsWindowsLineEndings` | `\r\n` line ends, two rows accepted |
| `skipsBlankLinesAndWhitespaceOnlyLines` | empty and whitespace-only lines ignored, two rows accepted, none rejected |
| `trimsNumericFields` | ` 2001 `, ` 1500 `, ` 40 ` parse to 2001, 1500, 40 |
| `rejectsInvalidRowsWithAMessageEach` | eight different invalid rows: eight rejections, eight messages in order (unknown genre with `record 1:` prefix, year range, priceMinor, ratingTenths, sku, field count 6, title length, year not an integer) |
| `rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile` | one accepted (the first `D-1`), two rejected with `duplicate sku BN-000001` and `duplicate sku D-1`; the first occurrence wins |
| `anUnterminatedQuoteIsAnError` | `IllegalArgumentException` whose message contains `unterminated` |
| `reportsAtMostTenErrorsButCountsAllRejections` | 15 invalid rows: `rejected` 15, `errors` size 10 |
| `tokenisingStopsOnceTheRowLimitIsExceeded` | 50,001 rows: `records(text, 50001)` throws `too many rows`, and `parse` throws |
| `exactlyTheMaximumNumberOfRowsIsTokenisedAndParsed` | 50,000 rows: 50,001 records including the header; parse accepts none and rejects 50,000 |
| `storeBumpsTheVersionOnlyWhenSomethingIsAccepted` | first import adds one book (total 101, version +1, id 101 has the SKU); the same file again accepts 0 and rejects 1 with the version unchanged; header-only import accepts 0 with the version unchanged |
| `storeRefusesAnImportThatWouldExceedTheCatalogueCeiling` | a store with 199,995 books and 10 new rows throws with a message containing `limit`; size and version unchanged |

### 13.4 `SearchEquivalenceTest` (8)

Setup: a 2,000-book snapshot and one instance of each engine; helper `assertSameResults(text, genre, limit, offset)` compares `total`
and the full item lists.

| Test | Assertion |
|---|---|
| `enginesReturnIdenticalResultsForManyQueries` | 14 texts (empty, single words, case variants, punctuation, repeated words, extra spaces, digits, unknown word, `of the`) at limits 20 and 100 |
| `enginesAgreeWithGenreFiltersAndPaging` | every genre with `garden` and with the empty query; offsets 5, 1,000 and 10,000; `of the` with a genre, limit 3, offset 1 |
| `queriesThatShouldMatchActuallyMatch` | `garden` and `of the` have matches; `zzzunknown` has none |
| `emptyQueryMatchesTheWholeCatalogue` | total 2,000 in both engines; per-genre totals equal an independent stream count |
| `resultsAreOrderedByRatingDescendingThenIdAscending` | for `the`, each neighbour pair respects rating descending and, on ties, id ascending |
| `pagesConcatenateToTheFullIndependentlyOrderedList` | pages of 100 up to the offset ceiling concatenate to a list built and sorted independently of the engines (own tokenisation check and own comparator) |
| `intersectOfSortedArraysIsCorrect` | six cases: overlap, disjoint, empty on either side, identical, single element in a longer list |
| `searchQueryRejectsOutOfRangeValues` | limit 0 and 101, offset -1 and 10,001 throw; a null text becomes the empty string |

### 13.5 `RecommendationCacheTest` (8)

| Test | Assertion |
|---|---|
| `boundedCacheEvictsTheLeastRecentlyUsedEntry` | capacity 3, four puts: size 3, `a` gone, `b`, `c`, `d` present, one eviction |
| `aGetRefreshesRecency` | after `get(a)` the eldest is `b`, which is evicted by the next put |
| `statisticsCountHitsMissesAndEvictions` | mode `bounded`, 1 hit, 1 miss, 1 eviction, size 2, bound 2 |
| `clearEmptiesTheCacheAndResetsCounters` | size, hits, misses and evictions all 0 after `clear` |
| `constructorRejectsANonPositiveBound` | bounds 0 and -1 throw |
| `leakyCacheGrowsWithoutBound` | 5,000 puts: size 5,000, evictions 0, bound -1, the first key still present |
| `concurrentPutsNeverExceedTheBound` | 4 threads released together by a latch, 2,000 puts each against bound 50; `stats().size()` never above 50 after any put; final size 50 and evictions 7,950 |
| `configurationHonoursModeAndGuardsTheLeakyBaseline` | `bounded` gives the bounded class, `leaky` with lab on gives the leaky class, `leaky` with lab off and an unknown mode throw `IllegalStateException` |

### 13.6 `RecommendationServiceTest` (9)

Setup per test: store with 1,000 books and 20 customers, bounded cache of 50, padding 16 bytes. The expected score is re-implemented in the
test, independently of production code.

| Test | Assertion |
|---|---|
| `firstCallMissesAndSecondCallHitsWithIdenticalItems` | first call `cacheHit` false, second true, 10 items, equal lists, version 1, customer 1 |
| `sessionAndLimitArePartsOfTheCacheKey` | different session, different limit and different customer each miss; the same key hits; four entries in the cache |
| `resultsFollowTheDocumentedScoreAndTieBreak` | customers 1 to 5: the service result equals an independently sorted top 7 (score descending, id ascending) |
| `scoreIsIntegerRatingPlusGenreBonusPlusRecency` | scores 610, 460, 450, 600 for four constructed cases |
| `unknownCustomerIsA404` | `ApiException` with status 404 and code `customer_not_found` |
| `anImportChangesTheCatalogueVersionAndThereforeTheCacheKey` | miss, hit, import one book, then a miss with version 2 |
| `limitIsHonouredAndSmallCataloguesReturnEverything` | limits 1 and 50 honoured; a 3-book catalogue returns 3 items for limit 10 |
| `manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound` | 300 sessions: size 50, evictions 250 |
| `paddingMustBeWithinItsDocumentedRange` | padding -1 and 2,000,000 throw |

### 13.7 `BookNestApiTest` (14)

`@SpringBootTest(RANDOM_PORT)` with `booknest.admin.token=test-token-not-a-secret` (an obviously fake literal), lab mode on and 2,000
seed books. Requests use `java.net.http.HttpClient` against `127.0.0.1`; bodies are checked by substring so no JSON library is needed.
All 14 tests share one application context (and therefore one catalogue and one cache) in method-order that JUnit does not guarantee to
be alphabetical or declaration order; the tests are written to be independent of each other (unique SKUs, unique sessions).

| Test | Assertion |
|---|---|
| `searchUsesTheIndexedEngineByDefault` | 200, `"engine":"indexed"`, total above 0 |
| `linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine` | linear and indexed give 200, the linear body names `linear`, equal totals, and the bodies are identical after replacing the engine name; `engine=bogus` gives 400 |
| `numericParametersAreValidated` | five invalid parameters (limit 0, 101, offset -1, 10,001, `limit=abc`) all 400; the `limit=0` body contains `invalid_parameter` |
| `genreAndQueryLengthAreValidated` | unknown genre 400; `fiction` 200; query of 101 characters 400; of 100 characters 200 |
| `bookLookupByIdFindsAndMisses` | id 1 has SKU `BN-000001`; id 999,999,999 gives 404 `book_not_found`; `abc` gives 400 |
| `recommendationsAreCachedAndValidated` | first call `cacheHit` false, second true; unknown customer 404 `customer_not_found`; bad session 400; limit 51 400; missing customer 400 |
| `cacheStatisticsShowTheBoundedCache` | 200, `"mode":"bounded"`, `"maxEntries":500` |
| `adminEndpointsRequireTheToken` | no token and wrong token give 401 on both admin endpoints |
| `importAddsBooksAndReimportIsHarmless` | first import with `text/csv; charset=utf-8`: 200, accepted 1; second: accepted 0, rejected 1; the imported book is searchable |
| `importRefusesBadMediaTypesAndBadHeaders` | `application/json` and `text/csvx` give 415; a bad header gives 400 `invalid_csv` |
| `importRefusesABodyOverFiveMebibytes` | 5 MiB plus one byte gives 413 `payload_too_large` |
| `cacheClearEmptiesTheCache` | a recommendation request, then `cache/clear` 200 `cleared`, then statistics show `"size":0` |
| `labEndpointsWorkAndEnforceTheirCaps` | allocate 64 KiB x 10 gives 640 KiB; `fib(20)` is 6765; `heldMs` 1; caps return 400 for `kb=1024&count=1000`, `kb=0`, `n=41`, `holdMs=201` |
| `errorBodiesNeverLeakInternals` | seven failing requests all answer 4xx and their bodies contain none of `Exception`, `at com.`, `java.`; unknown path is 404 and `POST /books` is 405 |

### 13.8 `SecureDefaultsApiTest` (7)

`@SpringBootTest(RANDOM_PORT)` with only the packaged defaults (no token, lab off, 10,000 books).

| Test | Assertion |
|---|---|
| `adminEndpointsAreDisabledWhenNoTokenIsConfigured` | import and cache clear both 503; the body names `admin_disabled` |
| `adminEndpointsStayClosedEvenWhenATokenIsPresented` | a caller presenting a token still gets 503 |
| `labEndpointsDoNotExistByDefault` | `/lab/allocate`, `/lab/cpu`, `/lab/contend` all 404 |
| `theEngineOverrideIsRefusedWithoutLabMode` | `engine=linear` and `engine=indexed` give 400; plain search 200 |
| `sensitiveActuatorEndpointsAreNotExposed` | `/actuator/env`, `heapdump`, `threaddump`, `beans` all 404 |
| `healthIsExposedAndReportsUp` | `/actuator/health` 200 and the body contains `"status":"UP"` |
| `theServerIsBoundToTheLoopbackAddress` | the injected `server.address` equals `127.0.0.1` (the property, not the bound socket) |

### 13.9 Coverage map and gaps

| Production class | Covered by | Not covered |
|---|---|---|
| `Tokens`, `Genre`, `SyntheticData`, `CatalogSnapshot` | directly and indirectly in unit tests | no direct test of `postings` content or `nextId` of an empty snapshot |
| `CsvImporter`, `CatalogStore` | `CsvImporterTest`, API tests | no concurrent-import test |
| search engines | `SearchEquivalenceTest`, API tests | no property-based or random-query test |
| caches, `CacheConfig` | `RecommendationCacheTest`, service and API tests | no test of `LeakyRecommendationCache.clear` or hit counters, no stampede test |
| `RecommendationService` | `RecommendationServiceTest` | `topBooks` is exercised only through the service |
| controllers, handler, admin, lab controller | API tests | `handleUnexpected` (500) is never triggered by a test |
| `AdminAuth` | API tests (401, 503) | no timing test (not measurable in a unit test) |
| `LoadGenerator`, `GcWorkload`, `OomDrill`, `LookupBenchmark`, `SeedCsv`, `Cli` | only indirectly, through scenarios | no unit tests: `requireLoopback`, `expand`, `percentile` and `Cli` are pure and testable (pending tests, see [10-TESTING.md](10-TESTING.md)) |
| scripts and scenarios | scenario assertions | no shell-level tests |

### 13.10 Determinism and isolation

All data comes from `SyntheticData`; no test uses a clock, a random generator or an external service. The only concurrency test
synchronises with a start latch and bounded `future.get`. The two integration classes bind a random loopback port. The tests do not
touch the file system. They do read the operating-system environment through Spring (observation O-09): `scripts/test.sh` now unsets every
`BOOKNEST_*` variable first (FIXED), but a direct `mvn test` or an IDE run with such variables exported is not protected (OPEN).

---

## 14. Design decisions

| Decision | Alternative considered | Why this way | Cost | ADR |
|---|---|---|---|---|
| Java 21 | Java 17, 25 | long-term support release with virtual threads and generational ZGC available | features of later JDKs unavailable | [ADR-001](adr/ADR-001-java-21-lts.md) |
| Spring Boot 4.0.0 with Spring MVC | WebFlux, plain servlet | thread-per-request is easy to profile; virtual threads are one property | pinned release not yet verified on the Mac | [ADR-002](adr/ADR-002-spring-boot-4-spring-mvc.md) |
| in-memory catalogue, no database | PostgreSQL, embedded H2 | the lab studies the JVM, not persistence; deterministic fixture | state lost on restart; no durability lessons | [ADR-003](adr/ADR-003-in-memory-catalogue-no-database.md) |
| immutable snapshot with copy-on-write and one volatile reference | `ReadWriteLock`, `ConcurrentHashMap` updates | lock-free reads and an easy correctness argument | O(total) rebuild per import, transient double memory | [ADR-004](adr/ADR-004-immutable-snapshot-copy-on-write.md) |
| inverted index with sorted posting lists next to a linear baseline | linear scan only, an embedded search library | demonstrates a CPU hotspot and its fix with identical semantics | memory for the index, rebuild cost | [ADR-005](adr/ADR-005-inverted-index-vs-linear-scan.md) |
| bounded LRU cache next to a leaky baseline | Caffeine, no cache | shows the leak and the fix in 65 lines | single lock, no TTL, no size in bytes | [ADR-006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) |
| G1 default, ZGC comparison harness | ZGC default, Parallel | the JDK default is the baseline; comparison is a measured experiment | two JVM flag sets to maintain | [ADR-007](adr/ADR-007-g1-default-with-zgc-comparison.md) |
| JFR for profiling, `jcmd` for dumps | async-profiler, VisualVM | ships with the JDK, no installation, low overhead | recordings can hold the environment; output parsing is text based | [ADR-008](adr/ADR-008-jfr-as-the-profiler.md) |
| hand-written timing harness | JMH | zero dependencies and visible mechanics | indicative numbers only | [ADR-009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md) |
| custom load generator with open and closed models | k6, JMeter | exact control, loopback guard, no install; teaches coordinated omission | limited features, one process | [ADR-010](adr/ADR-010-custom-load-generator-vs-k6-jmeter.md) |
| loopback binding, token admin, lab endpoints behind a property | open by default, Spring Security | secure defaults for a lab that contains deliberately dangerous endpoints | not a production security model | [ADR-011](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md) |
| shell scripts and a Maven wrapper generated on the Mac | Makefile, Gradle, committed wrapper | transparent, portable on macOS; no fabricated binaries | bash 3.2 constraints, text parsing | [ADR-012](adr/ADR-012-shell-scripts-maven-wrapper-bootstrap.md) |
| no containers | Docker Compose | JVM measurements are cleaner without a VM layer; Week 01 needs none | no resource-limit lessons yet | [ADR-013](adr/ADR-013-no-containers-in-week-01.md) |
| integers for money and rating | `double`, `BigDecimal` | exact comparison, simple scoring, no rounding questions | less realistic money model | covered in [04-CONCEPTS.md](04-CONCEPTS.md) |
| session label in the cache key | omit it | deliberate leak trigger for S01-01 | the key is a poor production design | [ADR-006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) |
| authentication check before media-type and size checks | validate first | an unauthenticated caller learns nothing and costs no body read | none | [ADR-011](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md) |
| manual media-type check instead of `consumes` | `@PostMapping(consumes = "text/csv")` | one error shape and the 401 ordering above | a little code | this document |
| `ApiException` as an unchecked exception with a stable code | checked exceptions, `ResponseStatusException` | stable machine codes and one error body | package cycle (O-01) | this document |
| plain `for` loops in hot paths | streams | the profile shows the real work and no lambda frames | slightly more verbose | this document |

---

## 15. Review observations (defects and limitations found while reading)

These were found by reading; none was reproduced by running (nothing was run). The first pass produced O-01 .. O-14. After a review
round changed the code, this table was reconciled with the CURRENT source: the Status column says FIXED (the current code was re-read
and the fix is present; static, NOT executed, so it still needs the named check on the Mac) or OPEN (still true of the current code).
The numbered master list with its own Status column lives in [17-VERIFICATION.md](17-VERIFICATION.md) section 8; the "17 item" column
below points at it, and the O-numbers here are local to this document. Severity: High (wrong results or security), Medium (a scenario
or script likely fails or misleads), Low (documentation mismatch, robustness), Info (design remark). Line numbers were removed where the
fixes made them stale; look the code up by file and method name.

| ID | Severity | Status | 17 item | Where | Observation | Suggested fix (or what was done) |
|---|---|---|---|---|---|---|
| O-01 | Info | OPEN | n/a | `recommend/RecommendationService.java` import of `api.ApiException`; `api/RecommendationController.java` | package cycle `api` and `recommend` | move `ApiException` to a neutral package |
| O-02 | Medium | FIXED (static, check C-12 pending) | 2 | `lab/OomDrill.java` (guard budget and block size), `scripts/oom-drill.sh`, scenario S01-08 | the guard used to retain up to half of the heap in 1 MiB arrays; under G1 with 1 MiB regions each such array is humongous and takes two regions, so the guard run could itself throw `OutOfMemoryError` and S01-08 would fail at `guard_oom_caught` and `guard_stopped`. Now the blocks are 256 KiB (below the humongous threshold) and the guard budget is `min(limit, quarter of the maximum heap)` | done; the exact retained figure of the default run still depends on young-generation sizing, so the scenario keeps its wide 10..63 MiB band (PREDICTED) |
| O-03 | Medium | FIXED (static, check C-05 pending) | 1 | `scripts/jfr-hotspots.sh` (the `jfr print` call) | `jfr print` limits stack traces to a small default depth, so `LinearBookSearch.search` or `Tokens.of` could fall below the cut and S01-04 assertion 6 could miss it | done: `jfr print --stack-depth 64 --events ...`; frames deeper than 64 are still cut |
| O-04 | Low | OPEN | 44 | `env.example` (last comment lines), `scripts/lib.sh` `ENV_KEYS`, `scripts/start.sh` token generation | `env.example` suggests a fixed admin token is possible ("unless you need a fixed token for a manual test"); `start.sh` always generates a random one, passes it only in the JVM's environment (overriding any exported value) and `ENV_KEYS` excludes the variable | reword the comment, or honour an exported `BOOKNEST_ADMIN_TOKEN` explicitly (`env.example` was not edited in the review round) |
| O-05 | Low | FIXED (static) | 36 | `lab/LoadGenerator.java` `execute` and `report` | status counts, `success_2xx` and `errors` used to include warm-up requests while percentiles and `measured_completed` excluded them | done: statuses, timeouts and connection errors are recorded only for measured requests; `sent` still counts all requests including warm-up; no automated test covers the accounting yet |
| O-06 | Low | FIXED (static) | 3 | `lab/LoadGenerator.java` `report` | `percentiles_optimistic=true` used to be printed only when arrivals were dropped | done: printed when `dropped > 0` OR `timeouts + connection_errors > 0`; residual: failed requests still have no latency sample |
| O-07 | Low | FIXED (static) | 8 | `scripts/lib.sh` `wait_ready`; `scripts/start.sh` | the script waited the full 90 seconds even if the JVM exited immediately | done: `wait_ready` calls `app_pid` each iteration and returns 1 at once when the JVM is gone; a JVM that stays alive but never becomes healthy still costs 90 s |
| O-08 | Low | OPEN | 5 | `scripts/lib.sh` `BASE_URL`, `scripts/start.sh` `--port` handling | `start.sh --port N` is not persisted: `health.sh`, `seed.sh`, `load.sh` helpers and scenarios build `BASE_URL` from `BOOKNEST_PORT` (default 20101) and would talk to the wrong port | document (done in 07 and 08: export `BOOKNEST_PORT=N` instead of `--port`) or persist the chosen port in `.run/` |
| O-09 | Low | FIXED for `scripts/test.sh` (static); OPEN for direct Maven or IDE runs | 6 | `scripts/test.sh` with `lib.sh`; `SecureDefaultsApiTest`, `BookNestApiTest` | the tests read the process environment through Spring: exported `BOOKNEST_ADMIN_TOKEN`, `BOOKNEST_LAB_ENABLED` or `BOOKNEST_CACHE_MAX_ENTRIES` change outcomes | done: `test.sh` unsets every `BOOKNEST_*` variable before Maven. Running `mvn test` directly, or from an IDE, with such variables exported is not protected; the tests themselves do not pin the properties |
| O-10 | Info | OPEN | 10 | `scenarios/S01-02.sh` (the young-collection comparison) | the assertion compares young-collection counts of two phases that differ in rate, size and users; it shows direction only, is weak, and passes when both counts are 0 | compare collections per gigabyte allocated; also assert the heavy count is at least 1 |
| O-11 | Info | OPEN (intentional) | n/a | `lab/LabController.java` `contend` | `Thread.sleep` inside `synchronized` pins a virtual thread on Java 21 (intentional for S01-05, relevant to `--vthreads` comparisons) | keep, and mention in the comparison write-up |
| O-12 | Low | OPEN | 13, 45 | `admin/AdminController.java` `importCsv` (the `readNBytes` call) | for a body far larger than 5 MiB the server stops reading after 5 MiB plus one byte; the container may close the connection instead of letting the client read the 413 body (client sees a connection reset). A body up to 5 MiB is held fully in memory (as bytes and then as a `String`) before parsing. The test sends only 1 byte too many | verify on the Mac; a `Content-Length` pre-check would give a deterministic 413 for declared sizes |
| O-13 | Info | OPEN | 40 | `recommend/RecommendationService.java` | no stampede protection (`get` then `put`, no single-flight); the version-in-key leaves stale generations until evicted | later-week topic; document in the comparison write-up |
| O-14 | Info | OPEN | 11 | `search/IndexedBookSearch.java`, `search/SearchOrdering.java` | the empty query and very common words make the indexed engine do O(N log N) work (`q=` is a full sort per request); `SearchOrdering.page` copies the matches before sorting | acceptable for the lab; a partial sort of the top `offset + limit` would avoid the full sort |
| O-15 | Low | OPEN (the `start.sh` guard itself is FIXED) | 37, 38 | `scenarios/S01-*.sh`, `scripts/run-scenario.sh` | every scenario body is `{ ... } 2>&1 \| tee "$OUT" \|\| status=$?`; bash ignores `set -e` inside a command list on the left of `\|\|`, so an unguarded failing command inside the group does not abort the scenario and later assertions can run on empty values. Only the `start.sh` call is explicitly guarded (`\|\| { echo "start.sh failed"; exit 1; }`, added to all seven server scenarios) | guard other commands the same way, or restructure so the group is not on the left of `\|\|` |
| O-16 | Medium | OPEN | 39 | `recommend/RecommendationService.java` (padding validation), `application.properties` | heap hazard: `padding-bytes` may reach 1 MiB and `max-entries` has no upper bound, so 500 entries x 1 MiB is about 500 MiB retained by a legal configuration (default 500 x 64 KiB = about 31 MiB, ESTIMATE from multiplication); on a 512 MiB heap this can end in `OutOfMemoryError` through configuration alone | validate the product, or cap `max-entries`; documented in 07 and 13 |
| O-17 | Low | OPEN (test gap) | 41 | `catalog/CatalogStore.java`; ADR-004 | no concurrent snapshot-swap stress test; INV-15 rests on the volatile-publication argument only | pending test P-01 in [10-TESTING.md](10-TESTING.md) |
| O-18 | Low | OPEN (test gap) | 42 | `SecureDefaultsApiTest.theServerIsBoundToTheLoopbackAddress` | the test asserts the resolved property `server.address` equals `127.0.0.1`, not the real listening socket | pending test P-21 in [10-TESTING.md](10-TESTING.md), or an `lsof` check by hand |
| O-19 | Medium | OPEN (test gap) | 43 | `lab/LoadGenerator.requireLoopback`; `CatalogStore` | INV-14 (the load generator targets loopback only) and INV-15 (no half-applied import) have no automated test | pending tests P-03 and P-01 |
| O-20 | Medium | OPEN (UNVERIFIED) | 27 | `pom.xml`, `ApiExceptionHandler`, all JSON-parsing scripts | Spring Boot 4.0.0, the `spring-boot-starter-webmvc` artifact name, package locations, Jackson 3 behaviour (key order and shape of the JSON the scripts parse) and the virtual-thread property are assumptions until checks C-01, C-02, C-15, C-16 run | follow the "if it fails" notes of those checks |
| O-21 | Low | FIXED (static) | 31 | `scripts/thread-dump.sh` | `--json` made the target JVM write a relative path inside ITS OWN working directory; with an arbitrary pid the file landed elsewhere | done: `--json` is allowed only for the BookNest pid from `.run/booknest.pid`, otherwise the script dies |
| O-22 | Low | FIXED (static) | 32 | `admin/AdminController.java` | invalid UTF-8 was silently replaced; the media type check and the audit trail were weaker | done: strict UTF-8 decode (400 `invalid_csv`), media type exactly `text/csv` with parameters allowed (else 415), one INFO log line per import and per cache clear; no automated test yet (17 item 46) |
| O-23 | Low | FIXED (static) | 33 | `scripts/lib.sh` `is_int`; `scripts/start.sh` and `scripts/gc-compare.sh` `--heap` | loose integer and heap-size validation | done: `is_int` is `-?[0-9]+` only; `start.sh --heap` takes 1 to 5 digits plus `m`/`M`/`g`/`G`, `gc-compare.sh --heap` 1 to 4 digits plus the same suffix |
| O-24 | Low | FIXED (static) | 34 | `scripts/seed.sh` | the admin token was not read on its own line, an empty token was not rejected, and a 4xx import response did not fail the script | done: `TOKEN="$(admin_token)"` on its own line, die when empty, `curl --fail-with-body` |
| O-25 | Medium | FIXED (static) | 35 | `lab/GcWorkload.java` | the original live-set `ArrayList` stayed reachable after `toArray`, so replaced blocks might not die and the live set could exceed `--live-mb` (labelled a "candidate defect" in 18) | done: the list variable is set to `null` after `toArray` |
| O-26 | Low | FIXED for S01-07 (static); OPEN for S01-02 and S01-04 | 7 | `scenarios/S01-07.sh` (and `S01-02.sh`, `S01-04.sh`) | assertions compared extracted values without proving that extraction worked | done for S01-07: both totals are asserted numeric first (56 assertions now); S01-04 still passes when both totals are empty |

---

## 16. Extension recipes and reading order

### 16.1 Recipes (what to change, what to keep true)

| Goal | Steps | Invariants to preserve |
|---|---|---|
| Add a search engine | implement `BookSearch`, add a field and a `case` in `SearchEngines.byName`, add it to `SearchEquivalenceTest` | share `Tokens` and `SearchOrdering`; results must equal the other engines |
| Add a cache implementation | implement `RecommendationCache` (thread-safe), add a `case` in `CacheConfig`, gate any flawed variant behind lab mode | statistics shape `CacheStats`; bound for anything reachable in production mode |
| Add an endpoint | new method in a controller, validate parameters, throw `ApiException` for client errors, add an API test with negative cases | one error body, no internals in messages, loopback and token rules |
| Add a lab endpoint | add to `LabController` with explicit caps, add a lab test and a no-lab 404 assertion | cap every input; keep it behind `@ConditionalOnProperty` |
| Add a catalogue field | extend `Book`, `SyntheticData`, `CsvImporter.HEADER`, validation, `SeedCsv`, fixtures and tests together | header must match exactly; importer and exporter must agree |
| Add a scenario | copy a scenario file, keep the header keys, add the id to `run-scenario.sh` validation (`S01-NN` pattern) and to [09-SCENARIOS.md](09-SCENARIOS.md) | trap cleanup, bounded durations, loopback only |
| Change a default | edit `application.properties` and the matching `@Value` default, then [07-CONFIGURATION.md](07-CONFIGURATION.md) and the tests that assert it | secure defaults stay secure |

### 16.2 Suggested reading order

1. `catalog/Book`, `Tokens`, `SyntheticData` (what the data is).
2. `catalog/CatalogSnapshot`, `CatalogStore` (how it is shared).
3. `search/*` (two engines, one semantics).
4. `cache/*` and `recommend/RecommendationService` (the leak and the fix).
5. `api/*`, `admin/*` (the HTTP edge and its error discipline).
6. `lab/LabController`, then the tools in `lab/` (what the experiments use).
7. `scripts/lib.sh`, `start.sh`, then one scenario end to end (S01-07 is the simplest, S01-01 the most instructive).
8. The tests, in the order `SyntheticDataTest`, `SearchEquivalenceTest`, `RecommendationCacheTest`, `BookNestApiTest`.

### 16.3 Cross-references

| Topic | Document |
|---|---|
| Component and deployment diagrams, scaling evolution | [03-ARCHITECTURE.md](03-ARCHITECTURE.md) |
| JVM, GC, JIT and collections theory | [04-CONCEPTS.md](04-CONCEPTS.md) |
| Properties, flags, ports, secrets | [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| Operating the lab | [08-RUNBOOK.md](08-RUNBOOK.md) |
| Scenario detail | [09-SCENARIOS.md](09-SCENARIOS.md) |
| Test catalogue and pending tests | [10-TESTING.md](10-TESTING.md) |
| Workload and measurement method | [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Threat model | [12-SECURITY.md](12-SECURITY.md) |
| Known defects and checks | [17-VERIFICATION.md](17-VERIFICATION.md) |
| Decision records | [adr/README.md](adr/README.md) |
| Study notes and glossary | [05-NOTES.md](05-NOTES.md) |

