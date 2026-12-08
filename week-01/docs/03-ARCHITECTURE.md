# 03 - Architecture (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. The diagrams describe the generated code as read; the system has never been started.
Estimates are labelled ESTIMATE, worked examples ILLUSTRATIVE. All infrastructure shown is local and simulated: there is no
real cloud, database, broker or payment provider.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [04 Concepts](04-CONCEPTS.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [12 Security](12-SECURITY.md) | [14 Cloud mapping](14-CLOUD-MAPPING.md) |
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [ADR index](adr/README.md) | repository:
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md) (section 8 maps BookNest to a cloud),
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md), [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md)

## 1. What this document covers

C4 context, container and component views; the local deployment; sequence diagrams for the main success paths and the
failure paths; data flow; the in-memory model (there is deliberately no database schema); concurrency; boundaries; sync
versus async choices; how the system would evolve; alternatives and trade-offs; failure modes. It does not repeat the
line-by-line code explanation ([06](06-CODE-WALKTHROUGH.md)) or the concept background ([04](04-CONCEPTS.md)).

## 2. Architectural drivers

| Driver | Statement | Consequence |
|---|---|---|
| Learning goal | Make JVM behaviour observable: heap, GC, JIT, threads, profiling, algorithmic cost | Small domain, intentionally flawed baselines next to fixes, every experiment scripted |
| No external dependencies | No database, no containers, no network calls (ADR-003, ADR-013) | All state in process memory; the process is the whole system |
| Secure by default (NFR-02) | Dangerous features exist only in lab mode and bind to loopback (ADR-011) | `booknest.lab.enabled=false` and an empty admin token by default |
| Identical results (INV-04) | An optimisation must not change answers | One tokenizer and one ordering rule shared by both engines (ADR-005) |
| Determinism (NFR-03) | Repeatable experiments | Synthetic data is a pure function of the index |
| Honest measurement | Predictions are not measurements | Blank result tables; scenario assertions are loose, directional thresholds |

Constraints: Java 21, Spring Boot 4.0.0 (UNVERIFIED), Spring MVC, Maven, bash 3.2 scripts, Apple Silicon laptop with 16 GB.

## 3. C4 level 1: system context

```mermaid
flowchart TB
    cust["Customer (person): searches books and views recommendations"]
    adm["Administrator (person): imports the catalogue by CSV"]
    ops["Operator (person): runs scenarios, captures JFR, GC logs, thread dumps"]
    sys["BookNest (software system): one Spring Boot JVM with an in-memory catalogue"]
    tools["JDK diagnostic tools: jcmd, jfr, unified GC log (local, simulated environment)"]
    cust -->|"HTTP GET on 127.0.0.1:20101"| sys
    adm -->|"HTTP POST with X-Admin-Token"| sys
    ops -->|"scripts/*.sh"| sys
    ops -->|"attach and read files"| tools
    tools -.->|"observe the JVM process"| sys
```

Everything outside the system boundary is either a person or a JDK tool. There is no upstream or downstream service. "Customer"
and "Administrator" are both curl commands or the load generator on the same machine in this lab.

## 4. C4 level 2: containers

A container here is a separately running process or a data store.

```mermaid
flowchart LR
    subgraph host["Your Mac (local, simulated environment)"]
        subgraph jvm["Container: BookNest application JVM (java -jar target/booknest.jar)"]
            web["Embedded Tomcat plus Spring MVC (platform threads by default)"]
            app["Application code: catalog, search, cache, recommend, admin, lab"]
            mem["In-process memory: snapshot, cache, customers"]
            web --> app --> mem
        end
        lg["Container: LoadGenerator JVM (java -cp target/classes)"]
        gw["Container: GcWorkload JVM (standalone)"]
        od["Container: OomDrill JVM, -Xmx64m (standalone, disposable)"]
        lb["Container: LookupBenchmark JVM (standalone)"]
        run[("File store: .run/ logs, pid, admin-token, JFR, dumps, results")]
    end
    lg -->|"HTTP, loopback only"| web
    jvm -->|"writes"| run
    gw -->|"writes GC log"| run
    od -->|"writes heap dump"| run
    lb -.->|"stdout only"| run
```

| Container | Technology | Responsibility | Lifetime |
|---|---|---|---|
| Application JVM | Java 21, Spring Boot 4.0.0, Tomcat, Spring MVC, actuator | Serve all endpoints; hold catalogue and cache | Started by `scripts/start.sh`, stopped by `scripts/stop.sh` |
| LoadGenerator JVM | Java 21, `java.net.http.HttpClient`, platform threads (closed) or virtual threads (open) | Bounded loopback load, latency percentiles | One command |
| GcWorkload JVM | Java 21, no Spring | Allocation workload for collector comparison | One command per collector |
| OomDrill JVM | Java 21, `-Xmx64m` | Controlled OutOfMemoryError and guard variant | One command |
| LookupBenchmark JVM | Java 21 | ArrayList versus HashMap timing | One command |
| `.run/` | Files, mode 600 for secrets (umask 077) | Logs, pid, per-run admin token, JFR, dumps, results | Until `reset.sh --yes` |

The tools run from `target/classes` with the plain JDK; only the application JVM runs Spring.

## 5. C4 level 3: components of the application JVM

```mermaid
flowchart TB
    subgraph api["package api"]
        bc["BookController"]
        rc["RecommendationController"]
        cc["CacheStatsController"]
        eh["ApiExceptionHandler, ApiException, ApiError"]
    end
    subgraph admin["package admin"]
        aa["AdminAuth: constant-time token check"]
        ac["AdminController: import and cache clear"]
    end
    subgraph lab["package lab (conditional on booknest.lab.enabled)"]
        lc["LabController: allocate, cpu, contend"]
    end
    subgraph search["package search"]
        se["SearchEngines"]
        ib["IndexedBookSearch (default)"]
        lbs["LinearBookSearch (flawed baseline)"]
        so["SearchOrdering: rating desc, id asc, paging"]
        sq["SearchQuery: validated limit and offset"]
    end
    subgraph recommend["package recommend"]
        rs["RecommendationService: score and top-k min-heap"]
    end
    subgraph cache["package cache"]
        cfg["CacheConfig: picks bounded or leaky"]
        brc["BoundedRecommendationCache (LRU)"]
        lrc["LeakyRecommendationCache (flawed baseline)"]
    end
    subgraph catalog["package catalog"]
        cs["CatalogStore: volatile snapshot reference, synchronized import"]
        snap["CatalogSnapshot: immutable"]
        imp["CsvImporter: pure parser and validator"]
        tok["Tokens: the single tokenizer"]
        syn["SyntheticData: deterministic fixture"]
    end
    bc --> se
    bc --> cs
    se --> ib
    se --> lbs
    ib --> so
    lbs --> so
    ib --> snap
    lbs --> snap
    ib --> tok
    lbs --> tok
    snap --> tok
    rc --> rs
    rs --> cs
    rs --> brc
    rs -.->|"only with --lab --leaky"| lrc
    cfg --> brc
    cfg -.-> lrc
    cc --> brc
    ac --> aa
    ac --> cs
    ac --> brc
    cs --> imp
    cs --> snap
    cs --> syn
    imp --> snap
```

Component responsibilities in one line each:

| Component | Responsibility | Key property |
|---|---|---|
| `CatalogStore` | Owns the current snapshot and the customers; serialises imports | Reads are one volatile read; writes are `synchronized` |
| `CatalogSnapshot` | Immutable view: books in id order, id map, SKU set, inverted index (token to ascending positions) | Built once per version, never mutated |
| `CsvImporter` | Parse and validate CSV text against a base snapshot | Pure function; never mutates the catalogue |
| `Tokens` | Lower-cased ASCII alphanumeric tokens of title and author | Used by index construction, linear search and query parsing |
| `IndexedBookSearch` | Intersect sorted posting lists, smallest first, then order and page | Cost depends on posting-list sizes, not on catalogue size |
| `LinearBookSearch` | Scan every book, re-tokenise on every query | Intentional O(N x text) CPU hotspot, lab-only |
| `SearchOrdering` | Rating descending, id ascending; page slicing | Shared by both engines |
| `RecommendationService` | Score books for a customer, keep top `limit` with a bounded min-heap, cache the result | O(N log limit) on a miss |
| `BoundedRecommendationCache` | Access-ordered `LinkedHashMap` with `removeEldestEntry`, every method `synchronized` | Size never exceeds `maxEntries` |
| `LeakyRecommendationCache` | Unbounded `HashMap` | Intentional leak, lab-only |
| `AdminAuth` | 503 while the token is empty; 401 on mismatch; `MessageDigest.isEqual` | Constant-time compare |
| `ApiExceptionHandler` | One error body for every failure; no internals | Extends `ResponseEntityExceptionHandler` |
| `LabController` | Allocation, CPU and contention endpoints, capped | Bean exists only in lab mode |

A compact class-level view of the central types:

```mermaid
classDiagram
    class CatalogStore {
        -volatile CatalogSnapshot snapshot
        +snapshot() CatalogSnapshot
        +importCsv(String) ImportReport
        +customer(long) Optional
    }
    class CatalogSnapshot {
        +version() long
        +books() List
        +byId(long) Book
        +postings(String) IntArray
        +nextId() long
    }
    class BookSearch {
        <<interface>>
        +name() String
        +search(CatalogSnapshot, SearchQuery) SearchResult
    }
    class IndexedBookSearch
    class LinearBookSearch
    class RecommendationCache {
        <<interface>>
        +get(String) Optional
        +put(String, CachedRecommendation) void
        +clear() void
        +stats() CacheStats
    }
    class BoundedRecommendationCache
    class LeakyRecommendationCache
    CatalogStore --> CatalogSnapshot : publishes
    BookSearch <|.. IndexedBookSearch
    BookSearch <|.. LinearBookSearch
    RecommendationCache <|.. BoundedRecommendationCache
    RecommendationCache <|.. LeakyRecommendationCache
```

## 6. Deployment view

One machine, one application process, loopback only. Everything is a local substitute for a production concern (see
[14](14-CLOUD-MAPPING.md)).

```mermaid
flowchart TB
    subgraph mac["Apple Silicon MacBook Air, macOS (single host, simulated production)"]
        subgraph proc["Process: java -Xms512m -Xmx512m -XX:+UseG1GC -jar target/booknest.jar --server.port=20101"]
            tomcat["Tomcat connector 127.0.0.1:20101, max 200 threads, accept-count 100, max-connections 8192"]
            heap["Heap 512 MiB: catalogue, cache, request garbage"]
            nonheap["Non-heap: metaspace, code cache, thread stacks, GC structures"]
        end
        files[".run/ and target/ on the SSD"]
        shell["bash scripts and scenarios"]
        jdk["jcmd, jfr from the same JDK 21"]
    end
    shell -->|"starts with BOOKNEST_ADMIN_TOKEN in the environment"| proc
    shell -->|"curl and LoadGenerator to 127.0.0.1"| tomcat
    jdk -.->|"attach to pid"| proc
    proc -->|"log, GC log, JFR on exit"| files
```

Start-up command assembled by `scripts/start.sh` (arguments depend on flags): `java -Xms$HEAP -Xmx$HEAP` plus
`-XX:+UseG1GC` or `-XX:+UseZGC -XX:+ZGenerational`, optional `-Xlog:gc*:file=...:time,uptime,level,tags`, optional
`-XX:StartFlightRecording=filename=...,settings=profile,dumponexit=true`, then `-jar target/booknest.jar` with
`--server.port`, and optionally `--booknest.lab.enabled=true`, `--booknest.cache.mode=leaky`,
`--spring.threads.virtual.enabled=true`, `--booknest.seed.books=N`. The token enters only as the environment variable
`BOOKNEST_ADMIN_TOKEN`. Heap sizes are fixed (`-Xms` equals `-Xmx`) so experiments are not distorted by heap resizing.

## 7. Sequence: successful search (indexed engine)

```mermaid
sequenceDiagram
    participant C as Client
    participant T as Tomcat worker thread
    participant BC as BookController
    participant CS as CatalogStore
    participant IB as IndexedBookSearch
    participant SN as CatalogSnapshot
    participant SO as SearchOrdering
    C->>T: GET /books?q=garden+river&limit=20
    T->>BC: search(q, genre, limit, offset, engine)
    BC->>BC: validate q length, genre, limit, offset (SearchQuery)
    BC->>CS: snapshot() - one volatile read
    CS-->>BC: CatalogSnapshot version V
    BC->>IB: search(snapshot, query)
    IB->>SN: postings("garden"), postings("river")
    SN-->>IB: two sorted int arrays
    IB->>IB: sort lists by length, intersect two-pointer merge
    IB->>SN: books().get(position) for each match, apply genre filter
    IB->>SO: page(matches, query)
    SO->>SO: copy, sort by rating desc then id asc, slice page
    SO-->>IB: SearchResult(total, items)
    IB-->>BC: SearchResult
    BC-->>T: BooksResponse(total, limit, offset, engine=indexed, V, items)
    T-->>C: 200 JSON
```

Notes: the snapshot is read once and used for the whole request, so the answer is internally consistent even if an import
publishes a new snapshot while the request runs. No lock is taken. The linear engine follows the same path except the
engine scans `snapshot.books()` and tokenises every book.

## 8. Sequence: recommendation, cache miss then hit

```mermaid
sequenceDiagram
    participant C as Client
    participant RC as RecommendationController
    participant RS as RecommendationService
    participant CS as CatalogStore
    participant CA as RecommendationCache
    C->>RC: GET /recommendations?customerId=1&limit=10&session=s1
    RC->>RC: validate limit 1..50 and session pattern
    RC->>RS: recommend(1, 10, "s1")
    RS->>CS: snapshot() and customer(1)
    CS-->>RS: snapshot version V, customer with favourite genre
    RS->>CA: get("V|1|10|s1")
    CA-->>RS: empty (miss, misses++)
    RS->>RS: topBooks: score every book, bounded min-heap of size 10
    RS->>CA: put("V|1|10|s1", CachedRecommendation with padding)
    RS-->>RC: Recommendation(cacheHit=false)
    RC-->>C: 200 JSON
    C->>RC: same request again
    RC->>RS: recommend(1, 10, "s1")
    RS->>CA: get("V|1|10|s1")
    CA-->>RS: entry (hit, hits++, entry becomes most recent)
    RS-->>RC: Recommendation(cacheHit=true)
    RC-->>C: 200 JSON
```

The cache key carries the catalogue version (an import makes old entries unreachable, INV-08) and the client-supplied
`session` (the deliberate leak trigger: one new session value is one new key). In the bounded cache the least recently
used entry is dropped when size would exceed 500; in the leaky cache nothing is ever dropped.

## 9. Sequence: administrator import (copy-on-write)

```mermaid
sequenceDiagram
    participant A as Administrator
    participant AC as AdminController
    participant AU as AdminAuth
    participant CS as CatalogStore
    participant CI as CsvImporter
    participant SN as New CatalogSnapshot
    participant R as Concurrent readers
    A->>AC: POST /admin/import (X-Admin-Token, text/csv, body)
    AC->>AU: require(token)
    AU-->>AC: ok (constant-time compare)
    AC->>AC: media type must be text/csv, read at most 5 MiB plus 1 byte
    AC->>CS: importCsv(text) - synchronized
    CS->>CI: parse(text, current snapshot)
    CI-->>CS: accepted books with new ids, rejected count, up to 10 errors
    CS->>SN: new CatalogSnapshot(version+1, old books plus accepted)
    Note over SN: builds list copy, id map, SKU set and inverted index off to the side
    CS->>CS: snapshot = next (single volatile write)
    CS-->>AC: ImportReport
    AC-->>A: 200 JSON accepted, rejected, errors, totalBooks
    R->>CS: snapshot() during the build
    CS-->>R: old snapshot (still complete and consistent)
```

A second administrator import waits on the store's monitor while the first builds; readers never wait. The rebuild is O(N)
over the whole catalogue (copy, id map, SKU set, index), accepted as the price of immutability at this size (ADR-004).

## 10. Sequence: failure paths

```mermaid
sequenceDiagram
    participant C as Client
    participant AC as AdminController
    participant AU as AdminAuth
    participant EH as ApiExceptionHandler
    C->>AC: POST /admin/import (no token configured on the server)
    AC->>AU: require(any)
    AU-->>EH: ApiException 503 admin_disabled
    EH-->>C: 503 body with status, error, message
    C->>AC: POST /admin/import (wrong token)
    AC->>AU: require(wrong)
    AU-->>EH: ApiException 401 unauthorized
    EH-->>C: 401
    C->>AC: POST /admin/import (right token, Content-Type application/json)
    AC-->>EH: ApiException 415 unsupported_media_type
    EH-->>C: 415
    C->>AC: POST /admin/import (right token, text/csv, 6 MiB body)
    AC-->>EH: ApiException 413 payload_too_large
    EH-->>C: 413
    C->>AC: POST /admin/import (right token, text/csv, wrong header)
    AC->>EH: ApiException 400 invalid_csv
    EH-->>C: 400
    C->>AC: any request that throws an unexpected exception
    AC-->>EH: RuntimeException
    EH->>EH: log with stack trace server-side only
    EH-->>C: 500 internal_error, generic message
```

Order of checks in `AdminController.importCsv`: token first (503 or 401), then media type (415), then the size-limited body
read (413), then parsing (400 for a bad header, an unterminated quote, more than 50,000 rows, or a result over 200,000
books). Standard MVC failures (404 unknown path, 405 wrong method, 400 bad parameter type, 415) keep the framework status
but receive the same body shape through `handleExceptionInternal`.

## 11. Data flow

```mermaid
flowchart LR
    csvfile["CSV text (administrator)"] -->|"POST body, at most 5 MiB"| ctl["AdminController"]
    ctl -->|"String"| imp["CsvImporter.parse"]
    imp -->|"accepted Book list, rejections"| store["CatalogStore.importCsv"]
    seed["SyntheticData.books(N)"] -->|"at start-up"| store
    store -->|"List of Book"| build["CatalogSnapshot constructor"]
    build -->|"tokens of title and author"| tok["Tokens.of"]
    tok -->|"token to ascending positions"| index["inverted index in the snapshot"]
    build --> snapshot["current snapshot (volatile)"]
    req["GET /books"] --> eng["search engine"]
    snapshot --> eng
    index --> eng
    eng -->|"matches"| ord["SearchOrdering.page"]
    ord -->|"BooksResponse"| json["JSON response"]
    rreq["GET /recommendations"] --> svc["RecommendationService"]
    snapshot --> svc
    svc -->|"key built from version, customer, limit, session"| cch["RecommendationCache"]
    cch -->|"hit: cached list"| json
    svc -->|"miss: top-k heap over all books"| cch
```

Data classes: books and customers (read-mostly, created at start-up or by import), the inverted index (derived from books,
rebuilt per snapshot), cached recommendation lists (derived, evictable, carry ballast), counters (cache statistics),
and operational artefacts (logs, JFR, dumps) written outside the JVM heap.

## 12. In-memory model (no database schema)

There is no schema and no database by decision (ADR-003): the catalogue is 10,000 small records that are read far more often
than written, state loss on restart is acceptable in a lab (the seed fixture returns), and the learning goal is JVM memory
behaviour, which a database would hide. The logical model is therefore a set of Java types, shown here as an entity diagram
for clarity; no table, key or index exists beyond what the diagram says about Java structures.

```mermaid
erDiagram
    CATALOG_SNAPSHOT ||--o{ BOOK : "holds in id order"
    CATALOG_SNAPSHOT ||--o{ POSTING_LIST : "indexes"
    POSTING_LIST }o--o{ BOOK : "lists positions of"
    BOOK }o--|| GENRE : "has"
    CUSTOMER }o--|| GENRE : "favours"
    CACHE_ENTRY }o--|| CUSTOMER : "computed for"
    CACHE_ENTRY }o--o{ BOOK : "ranks"
    CATALOG_SNAPSHOT {
        long version
        long nextId
    }
    BOOK {
        long id
        string sku
        string title
        string author
        enum genre
        int year
        int priceMinor
        int ratingTenths
    }
    CUSTOMER {
        long id
        string name
        enum favoriteGenre
    }
    POSTING_LIST {
        string token
        int_array positions
    }
    CACHE_ENTRY {
        string key
        long catalogVersion
        byte_array padding
    }
    GENRE {
        enum value
    }
```

| Structure | Java type | Mutability | Uniqueness and order |
|---|---|---|---|
| Books | `List<Book>` from `List.copyOf` | Immutable | Ascending id; ids dense from 1 and continuing on import |
| Id lookup | `Collections.unmodifiableMap(HashMap<Long,Book>)` | Immutable after construction | Id unique |
| SKU set | `Collections.unmodifiableSet(HashSet<String>)` | Immutable after construction | SKU unique (enforced by the importer) |
| Inverted index | `Map<String,int[]>` | Immutable after construction | Each array ascending; each position appears once per token |
| Customers | `List.copyOf` plus `Map.copyOf` | Immutable | Ids 1..N |
| Cache | `LinkedHashMap` (access order) or `HashMap` | Mutable, guarded by `synchronized` | Key unique; LRU order or insertion hash order |
| Version | `long` inside the snapshot | Immutable per snapshot | Starts at 1, plus 1 per accepted import |

Money is integer minor units (`priceMinor` 1299 means 12.99 in an invented currency) and ratings are integer tenths so the
recommendation score never touches floating point (INV-06).

Estimated footprint (ESTIMATE, not measured): a `Book` object is on the order of 50 bytes plus its three strings
(roughly 250 to 350 bytes together), so 10,000 books with the id map, SKU set and index come to a few MiB to under ten MiB.
The cache is the dominant consumer by design: 500 entries of 64 KiB padding is about 32 MiB, and 3,000 leaked entries about
188 MiB.

## 13. Concurrency and consistency view

| Shared state | Writers | Readers | Protection | Consequence |
|---|---|---|---|---|
| `CatalogStore.snapshot` (reference) | `importCsv` under `synchronized` | Every request thread | `volatile` write and read | Safe publication; a reader sees the old or new snapshot, never a mix |
| `CatalogSnapshot` contents | Constructor only | Every request thread | Final fields, unmodifiable wrappers, arrays never mutated after publication | No locks on the read path |
| Bounded cache map | `put`, `clear`, and also `get` (access order reorders) | All recommendation requests | One monitor on the cache object | Single contention point; critical sections are O(1) |
| Cache counters | Inside the same monitor | `stats()` | Same monitor | Consistent snapshot of hits, misses, evictions, size |
| `LabController.LOCK` | `/lab/contend` | none | Static monitor | Deliberate contention (S01-05) |
| `LatencyRecorder` in the load generator | Request threads | Reporter after join | `synchronized` | Not on the server |

Known concurrency properties and limits:

- **Cache stampede is not prevented.** `RecommendationService` does `get`, computes on a miss, then `put`: two simultaneous
  misses for the same key both compute. The result is identical, so correctness holds; cost is duplicated. Request
  coalescing is discussed in [18](18-TECHNOLOGY-COMPARISONS.md) and is not implemented.
- **A single lock on the cache is a scalability ceiling.** At this scale the critical sections are tiny; a striped cache or
  a library cache would be the next step.
- **Imports serialise.** Two administrators importing at once queue on the store's monitor. Readers are unaffected.
- **No transactions exist** and none are needed: the only multi-step state change is the publication of one reference.
- Threads: Tomcat uses up to 200 platform worker threads by default (`server.tomcat.threads.max`); with `--vthreads` each
  request runs on a virtual thread. Virtual threads do not reduce CPU work and do not remove monitor contention (S01-05
  predicts the same BLOCKED pattern; the JSON thread dump shows virtual threads, `Thread.print` does not).

## 14. Scaling evolution

How the system would change as demand or requirements grow. This is a design exercise (ILLUSTRATIVE); nothing here was built
or measured. Triggers and migration steps are in [21](21-MIGRATION-AND-EVOLUTION.md); capacity arithmetic is in
[19](19-CAPACITY-PLANNING.md) and [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md).

```mermaid
flowchart LR
    s0["Stage 0 (this week): one JVM, in-memory catalogue, in-process cache"] -->|"CPU or latency limit"| s1["Stage 1: tune the single JVM: heap, G1 or ZGC, virtual threads, profile with JFR"]
    s1 -->|"availability or throughput limit"| s2["Stage 2: two or more identical replicas behind a load balancer"]
    s2 -->|"imports and cache differ per replica"| s3["Stage 3: catalogue leaves process memory: database plus search index, shared cache"]
    s3 -->|"large imports, many tenants, global traffic"| s4["Stage 4: asynchronous import pipeline, read replicas or CDN, autoscaling"]
```

| Stage | Change | New problem it introduces | Why Week 01 does not do it |
|---|---|---|---|
| 0 | Current design | Single point of failure; restart loses imports | Learning JVM behaviour needs one visible process |
| 1 | Tune heap, collector, thread model; fix hotspots with evidence | Tuning can be wrong without measurement | This is the content of S01-01 to S01-09 |
| 2 | Replicas behind a load balancer | An import reaches one replica only; each replica has its own cache and its own catalogue version; hit ratio falls with replica count | State is in process memory; needs a shared source of truth first |
| 3 | Database and search index; shared cache | Consistency, schema, latency to the database, connection budgets (Week 02 onward) | Out of scope; ADR-003 gives the trigger |
| 4 | Import as an asynchronous job reading from object storage; autoscaling; JVM warm-up management | Operational complexity, idempotent jobs, observability | Out of scope; see [CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md) section 8 |

The Week 01 invariants that must survive every stage: identical results across implementations and replicas, a bounded cache,
admin disabled unless authenticated, and no client-controlled value of unbounded cardinality in a cache key.

## 15. Boundaries and trust zones

```mermaid
flowchart LR
    subgraph untrusted["Untrusted: any local HTTP client"]
        c["curl, browser, LoadGenerator"]
    end
    subgraph boundary["Loopback boundary: 127.0.0.1:20101"]
        pub["Public read endpoints: /books, /recommendations, /cache/stats, actuator health and metrics"]
        adm["Token-protected: /admin/*"]
        lab["Lab-only, absent by default: /lab/*, engine override, leaky cache"]
    end
    subgraph trusted["Trusted: the operator's shell and the JVM process"]
        tok[".run/admin-token mode 600, env var BOOKNEST_ADMIN_TOKEN"]
        art[".run/ artefacts: JFR, heap dumps, logs"]
    end
    c --> pub
    c -->|"X-Admin-Token"| adm
    c -.->|"only when lab mode is on"| lab
    tok --> adm
    art -.->|"may contain the environment"| tok
```

Validation happens at the boundary: every parameter is checked in the controller (limits above), CSV bytes are bounded
before parsing, and client-visible error text comes only from messages written to be client-safe (`ApiException`,
`SearchQuery`, `CsvImporter`, `CatalogStore`); any unexpected exception is replaced by a generic message. The residual risks (shared token, cache
churn by a hostile `session` value even in bounded mode, loopback assumption, artefacts containing the environment) are
analysed in [12](12-SECURITY.md).

## 16. Synchronous versus asynchronous choices

| Concern | Choice | Reason | Alternative and why not now |
|---|---|---|---|
| Request handling | Synchronous Spring MVC, thread per request (platform threads by default, virtual with `--vthreads`) | Simple stack traces, thread dumps and profiles; the goal is to observe threads (ADR-002) | WebFlux: nonblocking has no benefit when all work is CPU on in-memory data |
| Search and recommendation | In-line computation | Microseconds to low milliseconds of CPU; no I/O to wait for | Queue or async: adds latency and complexity without freeing a waiting thread |
| Import | Synchronous in the request; the response is the report | At most 50,000 rows and 5 MiB, so the call is short | Asynchronous job with a status endpoint: needed when imports take minutes (Stage 4) |
| Cache fill | Synchronous compute-on-miss | Simplicity; stampede accepted | Refresh-ahead or coalescing: more machinery, see [18](18-TECHNOLOGY-COMPARISONS.md) |
| Observability | Pull: actuator, `jcmd`, `jfr` files read after the fact | No monitoring stack in Week 01 | Push metrics and traces: Week 20 |
| Load generation | Closed model with platform threads, open model with virtual threads and a semaphore | Different questions (see [11](11-PERFORMANCE.md)) | External k6 or JMeter: ADR-010 |

There is no asynchronous messaging, no scheduled job and no background thread in the application. The only asynchronous
element is the JFR recorder and the JVM's own GC threads.

## 17. Alternatives considered and trade-offs

| Decision | Chosen | Main alternatives | Trade-off accepted | ADR |
|---|---|---|---|---|
| Catalogue storage | In-memory snapshot | Embedded or external database | No persistence, one process; gain: nothing hides JVM behaviour | 003 |
| Concurrency of the catalogue | Immutable snapshot, copy-on-write, one volatile reference | `ReadWriteLock`, `ConcurrentHashMap` mutated in place, persistent data structures | O(N) rebuild per import; gain: lock-free reads and no torn state | 004 |
| Search | Inverted index of sorted posting lists; linear baseline kept for comparison | Lucene, database full-text, trie, sorted array with binary search | Extra memory and rebuild cost; gain: cost depends on matches, not catalogue size | 005 |
| Cache | Bounded LRU in a `LinkedHashMap` with a leaky baseline | Caffeine, Redis, TTL-only cache | One lock; no TTL, no byte bound; gain: clear and testable eviction behaviour | 006 |
| Garbage collector | G1 default, ZGC comparison | Parallel, Serial, Shenandoah | G1 is a general default; the comparison is a measurement, not a verdict | 007 |
| Profiler | JFR | async-profiler, VisualVM, YourKit | JFR text parsing by script is fragile (check C-05); gain: built into the JDK, low overhead | 008 |
| Micro-benchmark | Hand-written harness | JMH | Indicative numbers only; gain: no extra dependency and a lesson in benchmark pitfalls | 009 |
| Load tool | Own Java generator | k6, JMeter, wrk | Maintenance of a small tool; gain: coordinated omission handled explicitly, loopback guard, no install | 010 |
| Exposure | Loopback, per-run token, lab flags | Basic auth, mTLS, open lab endpoints | Shared secret on disk; gain: safe by default without infrastructure | 011 |
| Scripts | bash 3.2 and Maven wrapper bootstrap | Makefile, Gradle, Python | Shell portability limits; gain: runs on stock macOS | 012 |
| Packaging | No containers | Docker Compose | Not representative of container memory limits; gain: no VM layer to confuse JVM measurements | 013 |

## 18. Failure modes and degradation

| Failure | Detection | Behaviour | Recovery |
|---|---|---|---|
| Heap exhaustion by the leaky cache (S01-01) | `/cache/stats` size rising, heap after GC rising, GC log | Slower GC then `OutOfMemoryError` | Restart without `--leaky`; fix the key |
| CPU saturation by linear search (S01-04) | JFR execution samples, low throughput | Latency and throughput degrade | Use the indexed engine |
| Monitor contention (S01-05) | Thread dump shows BLOCKED threads | Throughput capped by the critical section | Shorten the critical section |
| Oversized or hostile import | 413, 400 | Request refused before or during parsing | Fix the file |
| Process killed (SIGKILL) | pid file stale | All imports lost (memory only); JFR file possibly not written (check C-20) | `start.sh`; re-import |
| Port occupied | `start.sh` refuses (`port ... already answers HTTP`) | No start | Pick another port or stop the other process |
| Admin token lost | `.run/admin-token` deleted | Admin calls fail 401 | Restart: a new token is generated |
| Unexpected exception | 500 with a generic body; stack trace in the log | One request fails; process continues | Read `.run/logs/booknest.log` |
| JVM crash during JFR dump | missing `.jfr` | Scenario assertion fails | Rerun; use `stop.sh` rather than `kill -9` |

## 19. Observability architecture

| Signal | Source | How to read it | Limits |
|---|---|---|---|
| Health | `GET /actuator/health` (no details) | `scripts/health.sh` | Says UP when the context is up; says nothing about cache or heap |
| Metrics | `GET /actuator/metrics/<name>` (names such as `jvm.memory.used`, `jvm.gc.pause`, `http.server.requests`: UNVERIFIED for Boot 4, check C-10) | `curl` or `lib.sh heap_used_mib` | JSON shape UNVERIFIED (C-06) |
| Cache evidence | `GET /cache/stats` | `curl` | Counters reset by `clear` |
| GC behaviour | `-Xlog:gc*` file | `grep`, read the log | Format depends on collector |
| CPU and allocation profile | JFR (`profile` settings, dumped on exit) | `scripts/jfr-hotspots.sh`, `jfr summary`, Mission Control | Text layout UNVERIFIED (C-05); recordings may contain the environment |
| Thread state | `jcmd PID Thread.print`, `Thread.dump_to_file` | `scripts/thread-dump.sh` | A single dump is a snapshot; take several |
| Heap composition | `jcmd PID GC.class_histogram`, heap dump | Histogram text, a heap analyser | Dumps are large and sensitive |
| Application log | `.run/logs/booknest.log` | `tail` | Contains no secrets by design; the admin import logs only byte counts and the report |

## 20. Illustrative memory budget (ESTIMATE)

For the default `-Xmx512m` with the bounded cache full (500 entries of 64 KiB each):

| Item | Approximate size | Basis |
|---|---|---|
| Catalogue snapshot (books, id map, SKU set, index) | roughly 3 to 8 MiB | ESTIMATE from object sizes (see [04](04-CONCEPTS.md) section 4.3) |
| Customers | negligible | 100 small records |
| Bounded cache, full | about 32 MiB plus entry overhead | 500 x 65,536 bytes |
| Leaky cache after 3,000 sessions | about 188 MiB | 3,000 x 65,536 bytes |
| Request garbage | transient | Depends on request rate; collected by young collections |
| Headroom | the rest of the 512 MiB | G1 needs free regions to evacuate; do not run near the limit |

Non-heap memory (metaspace for loaded classes, code cache for JIT output, thread stacks, GC data structures, direct buffers)
adds to the process footprint beyond `-Xmx`; see [04](04-CONCEPTS.md) sections 4 and 5. All values are ESTIMATE until you
measure heap after GC and process resident size on your machine ([11](11-PERFORMANCE.md)).

## 21. Decision map

| Topic | Where decided |
|---|---|
| Java 21 | [ADR-001](adr/ADR-001-java-21-lts.md) |
| Spring Boot 4, Spring MVC | [ADR-002](adr/ADR-002-spring-boot-4-spring-mvc.md) |
| In-memory catalogue | [ADR-003](adr/ADR-003-in-memory-catalogue-no-database.md) |
| Immutable snapshot | [ADR-004](adr/ADR-004-immutable-snapshot-copy-on-write.md) |
| Inverted index | [ADR-005](adr/ADR-005-inverted-index-vs-linear-scan.md) |
| Bounded cache | [ADR-006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) |
| G1 and ZGC | [ADR-007](adr/ADR-007-g1-default-with-zgc-comparison.md) |
| JFR | [ADR-008](adr/ADR-008-jfr-as-the-profiler.md) |
| Timing harness | [ADR-009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md) |
| Load generator | [ADR-010](adr/ADR-010-custom-load-generator-vs-k6-jmeter.md) |
| Exposure and lab endpoints | [ADR-011](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md) |
| Scripts and wrapper | [ADR-012](adr/ADR-012-shell-scripts-maven-wrapper-bootstrap.md) |
| No containers | [ADR-013](adr/ADR-013-no-containers-in-week-01.md) |
