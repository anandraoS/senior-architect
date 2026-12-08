# 04 - Concepts (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. This is the conceptual backbone of the week. It explains technology well beyond the
subset the project implements and says explicitly what the project does not demonstrate. Statements about HotSpot defaults
are from general knowledge of Java 21 and are UNVERIFIED on your JDK build unless a verification check (C-nn) covers them.
Numbers are ILLUSTRATIVE or ESTIMATE; nothing was measured.

Navigation: [README](../README.md) | [03 Architecture](03-ARCHITECTURE.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) | [11 Performance](11-PERFORMANCE.md) |
[18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) | [17 Verification](17-VERIFICATION.md) |
[ADR-001](adr/ADR-001-java-21-lts.md), [ADR-004](adr/ADR-004-immutable-snapshot-copy-on-write.md),
[ADR-005](adr/ADR-005-inverted-index-vs-linear-scan.md), [ADR-006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md),
[ADR-007](adr/ADR-007-g1-default-with-zgc-comparison.md), [ADR-008](adr/ADR-008-jfr-as-the-profiler.md),
[ADR-009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md)

## 1. How to read this document

Each section follows the same pattern: what the concept is, how it works inside, what people commonly get wrong, when to use
or avoid it, and where (if anywhere) Week 01 shows it. Section 22 maps concepts to files and scenarios; section 23 lists what
is only explained here and never executed.

Demonstrated by the project versus explained only:

| Topic | Demonstrated in Week 01? | Where |
|---|---|---|
| Heap retention and a memory leak | Yes | S01-01, `LeakyRecommendationCache` |
| Bounded LRU cache | Yes | `BoundedRecommendationCache`, S01-01 |
| Allocation pressure, young collections | Yes | S01-02, `/lab/allocate`, `GcWorkload` |
| G1 versus generational ZGC | Yes (comparison script) | S01-03, `scripts/gc-compare.sh` |
| CPU hotspot and JFR sampling | Yes | S01-04, `LinearBookSearch` |
| Lock contention and thread dumps | Yes | S01-05, `/lab/contend` |
| JFR allocation profiling | Yes | S01-06 |
| Controlled OutOfMemoryError, heap dump | Yes | S01-08, `OomDrill` |
| ArrayList versus HashMap | Yes (indicative harness) | S01-09, `LookupBenchmark` |
| Immutable snapshot and safe publication | Yes (by design, one volatile field) | `CatalogStore`, `CatalogSnapshot` |
| Inverted index, sorted-list intersection, top-k heap, LRU | Yes | `IndexedBookSearch`, `RecommendationService`, `BoundedRecommendationCache` |
| Class loading, JIT tiers, metaspace, code cache | Explained only; observable with flags you add yourself | sections 3, 5, 6 |
| Shenandoah, Parallel, Serial, Epsilon | Explained only | section 10 |
| Virtual threads | Switch exists (`--vthreads`), no scenario asserts on it | sections 13, [18](18-TECHNOLOGY-COMPARISONS.md) |
| Container-aware JVM sizing | Not demonstrated (no containers, ADR-013) | section 23 |

## 2. The JVM as a system

A Java program is compiled by `javac` into class files holding bytecode, a compact instruction set for a stack machine. The
Java Virtual Machine loads those classes, verifies them, and executes them, first by interpreting and later by compiling hot
methods to native code. HotSpot, the JVM in OpenJDK builds (Temurin, Corretto, Zulu, Oracle JDK), is the implementation
assumed here. Other JVMs exist (OpenJ9, GraalVM with its own compiler or native image) with different collectors and tuning.

```mermaid
flowchart LR
    src["Java source"] -->|"javac"| bc["class files (bytecode)"]
    bc --> cl["Class loader subsystem: load, link, initialise"]
    cl --> rda["Runtime data areas: heap, thread stacks, metaspace, code cache"]
    rda --> ee["Execution engine: interpreter, C1, C2, GC"]
    ee --> os["Operating system: threads, memory, files, sockets"]
```

Key parts:

| Part | Role | Notes for this project |
|---|---|---|
| Class loader subsystem | Finds class bytes, defines classes, links, initialises | Spring Boot's executable jar uses its own loader (section 3) |
| Heap | All objects and arrays; shared by threads; managed by the GC | Sized with `-Xms` and `-Xmx` (512 MiB default in `start.sh`) |
| Thread stacks | One stack of frames per thread; locals, operands, return addresses | Tomcat creates up to 200 platform threads |
| Metaspace | Class metadata in native memory | Grows with loaded classes (Spring loads thousands) |
| Code cache | JIT-compiled machine code | Fills as methods heat up |
| Interpreter, C1, C2 | Execute bytecode at different speed and compile cost | Section 6 |
| Garbage collector | Reclaims unreachable objects | G1 default, ZGC comparison (sections 7 to 10) |
| JNI, native libraries | Calls into native code | Not used by the project |
| JVMTI, JFR, MXBeans | Observability | JFR and `jcmd` are used (section 14) |

JDK versus JRE: since Java 11 there is no separate JRE download from most vendors; the JDK contains `java`, `javac`, `jcmd`,
`jfr`, `jstack`, `jmap`, `jstat`, `jlink`. The scripts need `jcmd` and `jfr` from the same JDK as `java` (check C-18).

Misconception: "Java is interpreted." It starts interpreted, but hot code is compiled to native code by the JIT, often
beating naive ahead-of-time code because the JIT knows the actual types and branch frequencies at run time.

## 3. Class loading, linking and initialisation

### 3.1 Phases

1. **Loading.** A class loader finds the bytes (from a jar, directory or network) and creates a `Class` object plus metadata.
2. **Linking.** Three sub-steps: *verification* (bytecode is structurally valid and type-safe), *preparation* (static fields
   get default values, memory is allocated), *resolution* (symbolic references in the constant pool become direct references,
   often lazily on first use).
3. **Initialisation.** Static initialisers and static field initialisers run, once, under a per-class lock. The Java
   Language Specification guarantees that initialisation happens-before any use of the class, which is why the "initialisation
   on demand holder" idiom is a safe lazy singleton.

Classes are loaded lazily: on the first `new`, static call, field access or reflective request. This is why the first
request after start-up is slower than the hundredth (loading, linking and interpretation are all cold), a first-order effect
in every benchmark in this week.

### 3.2 Loaders and delegation

| Loader | Loads | Parent |
|---|---|---|
| Bootstrap | `java.base` and core JDK modules | none (native) |
| Platform | Other JDK modules | Bootstrap |
| Application (system) | Classpath classes | Platform |
| Spring Boot `LaunchedClassLoader` (executable jar) | Nested jars in `BOOT-INF/lib` and `BOOT-INF/classes` | Application |

The default is *parent-first delegation*: a loader asks its parent before loading itself, which prevents user code from
replacing `java.lang.String`. Two classes with the same name loaded by different loaders are different types; this is the
root of `ClassCastException: X cannot be cast to X` and of many application-server leaks.

`target/booknest.jar` is an executable ("fat") jar: `java -jar` starts Spring Boot's launcher, which builds a class loader over
the nested dependency jars and then calls `BookNestApplication.main`. The lab tools (`LoadGenerator`, `GcWorkload`,
`OomDrill`, `LookupBenchmark`, `SeedCsv`) are started with `java -cp target/classes`, so they use the plain application loader
and no Spring at all.

### 3.3 What Spring adds

Spring Boot scans the classpath, creates proxies (CGLIB subclasses generated at run time), uses reflection and loads auto
configuration classes conditionally (for example `@ConditionalOnProperty` on `LabController`). A typical Boot application
loads several thousand classes (ESTIMATE; measure with `-Xlog:class+load` or `jcmd PID VM.classloader_stats`). Consequences:
start-up takes seconds, metaspace use is tens of MiB, and the JIT has a lot to compile during the first requests.

Not demonstrated, but worth knowing: class data sharing (CDS and AppCDS archives map pre-parsed class metadata to cut
start-up and memory), ahead-of-time compilation and native images (GraalVM) which trade peak throughput and dynamic features
for start-up, and CRaC-style checkpointing. The project uses none of them (they are relevant to Week 17 and cloud scaling).

### 3.4 Class unloading

A class is unloaded only when its loader becomes unreachable. In a plain `java -jar` application classes stay loaded for the
life of the process, so metaspace seldom shrinks. Hot-redeploy containers leak metaspace when something (a thread, a
`ThreadLocal`, a driver registration) still references the old loader.

### 3.5 Misconceptions

- "Static means loaded at start-up." No: static initialisers run at class initialisation, which is lazy.
- "More classes means a bigger heap." Class metadata is in metaspace (native memory), not in the heap; only the `Class`
  objects and static fields are on the heap.

## 4. Runtime memory areas: heap, stack and object layout

### 4.1 Heap versus stack

| Aspect | Heap | Thread stack |
|---|---|---|
| Holds | Objects and arrays | Frames: local variables, operand stack, return address |
| Shared between threads | Yes | No, one per thread |
| Managed by | Garbage collector | Push and pop at method call and return |
| Limit | `-Xmx` | `-Xss` (default about 1 MiB of reserved address space on 64-bit macOS and Linux; UNVERIFIED) |
| Failure | `OutOfMemoryError: Java heap space` | `StackOverflowError` (deep recursion), or `OutOfMemoryError: unable to create native thread` (too many threads) |
| Allocation cost | Pointer bump in a thread-local allocation buffer (TLAB) | Free (stack pointer move) |

Local variables of primitive type live in the frame; local variables of reference type hold a pointer to a heap object. A
local `int` is not "on the stack versus heap" in a way that matters, but an `int` field of an object is part of the object
on the heap. The JIT may remove an allocation entirely through *escape analysis* and *scalar replacement* when an object
never leaves a method; this is why microbenchmarks that allocate short-lived objects can show no allocation at all.

`HotspotMath.fib` shows the stack: recursion depth is at most `n` (40), so the stack is shallow, but the call tree has
exponentially many calls, which is what a CPU profile samples.

### 4.2 Allocation: TLABs

Each thread gets a thread-local allocation buffer in the young generation. Allocating an object is a pointer bump inside the
buffer without synchronisation; when the buffer fills, the thread fetches a new one (a slower path). Large objects bypass
the TLAB. JFR's `jdk.ObjectAllocationSample` event is emitted from these refill and outside-TLAB paths, so it samples
allocation without tracking every object (section 14).

### 4.3 Object layout and size arithmetic (Java 21, 64-bit, compressed oops)

An object has a header (12 bytes: 8-byte mark word and 4-byte compressed class pointer), then fields, padded to a multiple of
8 bytes. An array adds a 4-byte length (16-byte header). Compressed ordinary object pointers (4-byte references) are on by
default while the maximum heap is below roughly 32 GiB. Later JDKs offer smaller headers (compact object headers); do not rely
on that in Java 21.

ILLUSTRATIVE size of a `Book` (record in `catalog/Book.java`): header 12; one `long` (8); three `int` (12); four references
(`sku`, `title`, `author`, `genre`, 4 bytes each = 16): 48 bytes. Its strings are separate objects: a `String` object is
about 24 bytes plus a `byte[]` of 16 bytes header plus the Latin-1 characters padded to 8; so "The Silent Garden" (17
characters) costs about 24 + 40 = 64 bytes. Three strings per book: roughly 180 bytes. With the id-map node (32 bytes) and boxed
`Long` key (16 bytes), the SKU-set node (32 bytes) and about 25 bytes of posting-list entries, one book costs on the
order of 330 bytes (ESTIMATE). Ten thousand books are therefore about 3 to 4 MiB; the 500-entry bounded cache at 64 KiB of
padding is about 32 MiB, ten times the catalogue. That ratio is why the cache, not the catalogue, is the memory story of the week.

Interesting detail: `HashMap<Long, Book>` boxes the key. `Long.valueOf` caches only -128..127, so ids above 127 allocate a
16-byte `Long` per entry.

### 4.4 Generational heap layout

Most objects die young (the *weak generational hypothesis*). Collectors exploit it by allocating into a *young generation*,
collecting it often and cheaply (cost proportional to survivors, not to garbage), and promoting survivors to an *old
generation* collected rarely. A request in this project allocates mostly short-lived objects (token lists, `ArrayList`s,
response records, JSON buffers) that die before the next young collection; the catalogue snapshot is long-lived and is
promoted once and then sits in the old generation; cache entries live as long as they stay in the cache.

### 4.5 Misconceptions

- "Setting `-Xmx` limits the process memory." It limits only the heap; the process also needs metaspace, code cache, thread
  stacks, direct buffers and GC structures.
- "Objects live on the heap, primitives on the stack." Fields of heap objects are on the heap; and escape analysis can put
  objects "nowhere".
- "`null`-ing a local helps the GC." In compiled code liveness is analysed precisely; it matters only for long-running
  frames that keep a large structure reachable (see the note on `GcWorkload` in section 17.5).

## 5. Metaspace, code cache and native memory

| Region | Contents | Grows when | Limit flag (not set by the project) | Failure |
|---|---|---|---|---|
| Metaspace | Class metadata, method data | More classes load | `-XX:MaxMetaspaceSize` (unlimited by default) | `OutOfMemoryError: Metaspace` |
| Compressed class space | Class pointers when compressed | More classes | `-XX:CompressedClassSpaceSize` (1 GiB default) | `OutOfMemoryError: Compressed class space` |
| Code cache | JIT-compiled code, split into segments (non-method, profiled, non-profiled) | Methods get hot | `-XX:ReservedCodeCacheSize` (240 MiB with tiered compilation; UNVERIFIED) | JIT stops compiling; "CodeCache is full" warning, slower code |
| Thread stacks | One per platform thread | More threads | `-Xss`, OS limits | `unable to create native thread` |
| Direct buffers | `ByteBuffer.allocateDirect`, used by NIO and Tomcat connectors | I/O buffers | `-XX:MaxDirectMemorySize` (defaults to the max heap) | `OutOfMemoryError: Direct buffer memory` |
| GC data structures | Remembered sets, mark bitmaps, forwarding tables | Heap size, collector | Collector tuning | Footprint beyond `-Xmx` |
| Native libraries, malloc arenas | JNI, zlib, glibc/libmalloc | Use | OS | RSS growth without heap growth |

Native Memory Tracking (`-XX:NativeMemoryTracking=summary`, read with `jcmd PID VM.native_memory`) shows these regions. It
is not enabled by `start.sh`; add it as an experiment when you want to explain why resident memory exceeds `-Xmx`.

Worked example (ILLUSTRATIVE, assumptions stated): a `-Xmx512m` BookNest with 200 platform threads at the 1 MiB default
reservation reserves up to 200 MiB of address space for stacks, but physical pages are committed only as stacks are touched
(a few hundred KiB each is typical), so resident memory from stacks is far below the reservation. Resident set size is
therefore "heap used plus metaspace plus code cache plus touched stack pages plus GC structures", not "-Xmx".

## 6. JIT compilation

### 6.1 Tiered compilation

HotSpot starts in the interpreter and counts invocations and loop back-edges per method. Two compilers cooperate:

| Tier | Executed by | Profiling | Purpose |
|---|---|---|---|
| 0 | Interpreter | Collects counters and (later) type profiles | Start-up, rarely used code |
| 1 | C1 | None | Trivial methods that C2 cannot improve |
| 2 | C1 | Limited (counters) | When C2 queue is long |
| 3 | C1 | Full profile (branches, receiver types) | Normal route towards C2 |
| 4 | C2 | None needed | Peak performance; speculative, heavily optimised |

Typical defaults (UNVERIFIED on your build): a method is queued for tier 3 after roughly 200 invocations or about 2,000 for
invocations plus loop iterations, and for tier 4 after about 5,000 invocations or 15,000 combined. These thresholds scale with
compiler queue load. A long-running loop in a method called once is compiled via *on-stack replacement* (OSR): the JVM
swaps the running interpreted frame for a compiled one mid-loop.

### 6.2 What C2 does

- **Inlining** (small methods up to roughly 35 bytecodes always, hot ones up to about 325): removes call overhead and
  exposes further optimisation. Virtual calls are inlined speculatively when profiles show one or two receiver types
  (*monomorphic* or *bimorphic* call sites), guarded by a type check.
- **Escape analysis and scalar replacement:** no allocation for objects that do not escape.
- **Loop optimisations:** unrolling, range-check elimination, vectorisation for simple loops.
- **Lock elision and coarsening** for uncontended or redundant monitors.
- **Dead-code elimination and constant folding** (important for benchmarking, section 15).

### 6.3 Deoptimisation

Compiled code makes assumptions (a class was never loaded, a branch was never taken, a call site had one type). When an
assumption fails the code is *deoptimised*: execution drops back to the interpreter and the method is recompiled later.
Deoptimisation explains sudden latency blips after a new code path is exercised, and why performance can regress when a new
subclass is loaded.

### 6.4 Warm-up and why it matters in this project

| Where | Warm-up handling |
|---|---|
| `LoadGenerator` | `--warmup` seconds (default 2 s in timed mode, 0 in `--requests` mode) are executed but not recorded in percentiles |
| `LookupBenchmark` | One full round (`round = -1`) is run and discarded |
| `GcWorkload` | No explicit warm-up; the JIT warms during the first second of a 10 to 20 second run |
| Scenarios | S01-04 uses 2 s of warm-up; S01-01 uses `--requests` with no warm-up, so early requests include cold-start cost |
| Tests | Not applicable (no timing) |

Cold JVM behaviour in the first minute: more interpreted execution, class loading, compiler threads competing with
application threads for the same cores (on an 8-core M1 with 4 performance and 4 efficiency cores, thread placement by macOS
also influences results; UNVERIFIED), so first-run numbers are not steady-state numbers.

### 6.5 Observing the JIT (not wired into the scripts)

Experiments you can add yourself when you start the JVM by hand: `-XX:+PrintCompilation` (log of compiled methods),
`-XX:+UnlockDiagnosticVMOptions -XX:+PrintInlining` (inlining decisions), `-XX:TieredStopAtLevel=1` (C1 only: faster warm-up,
lower peak), `-Xint` (interpreter only, to see how slow it is), `-XX:-TieredCompilation` (C2 only). Use `jcmd PID Compiler.codecache`
to see code cache use. JFR events `jdk.Compilation` and `jdk.Deoptimization` also record this.

### 6.6 Misconceptions

- "Warm-up is a one-time cost, so ignore it." It repeats after every deployment and after deoptimisation storms; autoscaled
  services show it as slow new replicas.
- "The JIT makes everything fast." It cannot fix an algorithm; S01-04 shows a JIT-compiled O(N x text) scan still burning CPU.
- "C2 is always better than C1." For short runs C1-only can win on total time.

## 7. Garbage collection fundamentals

### 7.1 Reachability

An object is garbage when no chain of references leads to it from a *GC root*: local variables and operands in thread stacks,
static fields, JNI handles, active monitors, class loaders. The collector marks everything reachable and reclaims the rest.
There is no "reference count". A memory leak in Java is therefore *unintended reachability*: an object nobody will use again
is still reachable from a root. The `LeakyRecommendationCache` map is reachable from the `RecommendationService` bean, which
is reachable from the Spring context, a root through the application's class loader, so every entry is retained forever.

### 7.2 Core techniques

| Technique | Idea | Cost profile |
|---|---|---|
| Mark-sweep | Mark live, free dead in place | Fragmentation, sweep cost proportional to heap |
| Mark-compact | Mark live, slide them together | Pause proportional to live data; no fragmentation |
| Copying | Copy live objects to a new space, free the old | Cost proportional to live data; needs spare space |
| Generational | Separate young and old; collect young often | Needs write barriers and remembered sets |
| Concurrent marking | Mark while the application runs (snapshot-at-the-beginning or incremental update) | Barrier cost, floating garbage |
| Concurrent compaction | Move objects while the application runs (needs load barriers) | Complex, ZGC and Shenandoah |

*Stop-the-world (STW) pause*: all application threads stop at a safepoint. The pause target of a collector is a statement about
STW time, not about CPU spent in the background.

*Remembered sets and card tables*: to collect the young generation without scanning the old one, the JVM records which old
regions or cards hold references into young space. A *write barrier* runs on every reference store to maintain this, one of
the throughput costs of generational collectors.

*Promotion and tenuring*: survivors are copied between survivor spaces for a few cycles (tenuring threshold, default up to
15), then promoted to the old generation. Premature promotion (survivors too large for survivor space) fills the old
generation with short-lived objects, a classic tuning problem.

### 7.3 Throughput, latency, footprint

Every collector balances three goals; improving one costs another:

- **Throughput:** share of CPU time spent in the application rather than the collector.
- **Latency:** length (and predictability) of pauses.
- **Footprint:** memory needed beyond live data.

Heap headroom is the most powerful knob: a larger heap relative to live data means less frequent collection and cheaper
cycles. A collector operating near its limit pays dearly (back-to-back collections, then `OutOfMemoryError: GC overhead limit
exceeded` for Parallel or full-collection storms for G1).

### 7.4 What "heap after GC" tells you

The used heap right after a full collection approximates the *live set*. Used heap before collection is meaningless for leak
detection because it includes garbage not yet collected. This is the metric S01-01 uses: `lib.sh heap_used_mib` asks for a GC
with `jcmd PID GC.run` (equivalent to `System.gc()`, a full collection under G1 by default), waits a second, then reads the
actuator metric `jvm.memory.used` for the heap area. Predictions: the leaky cache holds about 3,000 x 64 KiB = 188 MiB more
than the bounded cache's 500 x 64 KiB = 32 MiB, a difference far above the 50 MiB assertion; the entire logic depends on the
metric JSON shape (check C-06).

## 8. G1 in depth

G1 ("Garbage First") is the default collector on machines with at least two processors and 1792 MiB or more of memory, the
"server-class machine" rule. On a smaller or single-CPU machine the JVM chooses Serial by default; `start.sh` therefore names
`-XX:+UseG1GC` explicitly so the choice never depends on ergonomics.

### 8.1 Structure

The heap is divided into equal-sized *regions* (1 MiB to 32 MiB, a power of two, chosen so there are about 2,048 regions).
Regions are labelled eden, survivor, old, or *humongous* (holding a large object) dynamically; generations are logical
sets of regions.

| Heap setting | Region size (ILLUSTRATIVE) | Number of regions |
|---|---|---|
| 64 MiB (`OomDrill`) | 1 MiB (minimum) | 64 |
| 256 MiB (S01-02) | 1 MiB | 256 |
| 512 MiB (default) | 1 MiB | 512 |
| 4 GiB | 2 MiB | 2,048 |
| 32 GiB | 16 MiB | 2,048 |

### 8.2 Collection kinds

| Kind | When | What |
|---|---|---|
| Young (evacuation pause) | Eden is full | STW; copy live objects from eden and survivors to survivors or old |
| Concurrent cycle | Old occupancy exceeds the initiating threshold (default starts at 45 percent, adapted at run time) | Concurrent start (piggy-backed on a young pause), concurrent mark with SATB, remark and cleanup pauses |
| Mixed | After a concurrent cycle | Young regions plus some old regions with the most garbage ("garbage first") |
| Full | Evacuation failure, humongous allocation failure | STW compacting collection of the whole heap (parallel since Java 10), the pause G1 tries to avoid |

*SATB (snapshot-at-the-beginning)*: marking sees the object graph as it was when marking began; a pre-write barrier records
overwritten references so nothing reachable at the start is missed. The price is *floating garbage*, objects that died after
the snapshot but survive until the next cycle.

*Pause-time goal:* `-XX:MaxGCPauseMillis` (default 200 ms) is a goal, not a guarantee. G1 sizes the young generation (5 to 60
percent of the heap by default) to hit it. The project does not set it.

### 8.3 Humongous objects

An object of at least half a region is *humongous*, allocated directly in contiguous old regions, bypassing the TLAB and
young collections. With 1 MiB regions, any array of 512 KiB or more is humongous. Consequences:

- A humongous object occupies a whole number of regions. A `byte[1048576]` has a 16-byte header, so it needs 1,048,592 bytes,
  which is more than one 1 MiB region: it takes **two** regions, so a drill built from 1 MiB blocks would waste about half
  of a 64 MiB heap and its retained total would depend on region layout.
- The review round therefore changed `OomDrill` to 256 KiB blocks (below the 512 KiB threshold, so ordinary objects) and
  made the `--guard` budget a quarter of the max heap. This was a predicted defect of the first version
  ([17](17-VERIFICATION.md) section 8 item 2, now FIXED in code, static, not executed); the S01-08 run and check C-12 on
  the Mac settle whether the arithmetic holds, and the scenario's wide assertion band of 10 to 63 MiB stays a PREDICTION.
- Fragmentation of free regions can make a humongous allocation fail although total free memory is sufficient.
- `GcWorkload` deliberately uses 64 KiB and 16 KiB blocks, below the humongous threshold for every heap size used, so the
  comparison between collectors is not dominated by humongous behaviour. `/lab/allocate` caps blocks at 1,024 KiB, so large
  `kb` values do create humongous objects (S01-02 uses 256 KiB, below the threshold for 1 MiB regions).

### 8.4 Failure and tuning

*Evacuation failure* ("to-space exhausted"): no free region to copy survivors into; G1 falls back to a full collection. Signs in
the log: `To-space exhausted`, `Pause Full`. Remedies: more heap headroom, lower initiating threshold, fix the allocation
site first. Tuning knobs (not used by the project): `-XX:MaxGCPauseMillis`, `-XX:G1HeapRegionSize`, `-XX:InitiatingHeapOccupancyPercent`,
`-XX:G1ReservePercent` (default 10 percent), `-XX:G1NewSizePercent`. The usual advice stands: set heap size and
`MaxGCPauseMillis`, measure, and avoid micro-managing generation sizes because that disables G1's adaptation.

### 8.5 Reading a G1 log (ILLUSTRATIVE line, format UNVERIFIED on your build)

```text
[2.345s][info][gc] GC(12) Pause Young (Normal) (G1 Evacuation Pause) 310M->45M(512M) 4.123ms
```

Read: collection number 12, a young pause, heap before 310 MiB, after 45 MiB, capacity 512 MiB, pause 4.1 ms. The scripts count
lines matching `Pause Young.*[0-9]ms *$` (S01-02) and `Pause.*[0-9]ms *$` (`gc-compare.sh`). The text in this block is an
example of the format, not an observed log.

## 9. ZGC and generational ZGC

### 9.1 Goals and mechanism

ZGC targets very short pauses regardless of heap size (sub-millisecond for the pauses that remain, typically independent of
live-set size and heap size, since STW work is limited to root scanning and synchronisation). It does the expensive work
(marking, relocation, reference processing) *concurrently* with application threads.

Mechanism in brief (the details differ between the non-generational and the generational variant):

- Reference loads pass through a **load barrier**: a small check on pointer metadata bits tells whether the reference is
  current; if not, the barrier fixes ("heals") it, possibly after relocating the object. Generational ZGC adds **store
  barriers** to maintain remembered sets between generations.
- Memory is divided into pages (*small* 2 MiB, *medium* 32 MiB, *large*, sized for one object); live pages with much garbage
  are selected and their live objects relocated concurrently, then the page is freed.
- Marking is concurrent; the collector tracks liveness per page and uses forwarding tables to find relocated objects.

### 9.2 Generational ZGC in Java 21

| JDK | Behaviour of `-XX:+UseZGC` |
|---|---|
| 21 (this project) | Non-generational ZGC. Add `-XX:+ZGenerational` for the generational variant (JEP 439) |
| 23 | Generational is the default; the flag is deprecated (JEP 474) |
| 24 | Non-generational mode removed (JEP 490) |

The scripts use `-XX:+UseZGC -XX:+ZGenerational` and require Java 21; on another JDK major version they refuse to run. The
flag combination is check C-04. Generational ZGC collects young objects separately, which lowers CPU and memory overhead for
workloads that allocate many short-lived objects, as BookNest's request path does.

### 9.3 Costs and behaviour

| Aspect | G1 | Generational ZGC |
|---|---|---|
| STW pause | Proportional to survivors and region count; milliseconds to tens of ms | Very short, mostly independent of heap size |
| Throughput | Usually higher on small heaps | Barrier overhead; concurrent threads compete for cores |
| Memory overhead | Remembered sets, reserve | Higher (forwarding tables, remembered sets, need headroom) |
| Failure under overload | Evacuation failure then full GC (long pause) | Allocation stall: application threads wait for the collector (visible as latency, not as one long pause) |
| Tuning surface | Larger | Smaller (heap size, `-XX:SoftMaxHeapSize`, concurrent GC threads) |
| Best suited | General services, moderate heaps | Latency-sensitive services, large heaps, spare cores |

Honest expectation for this project (PREDICTED, not measured, and the S01-03 assertions do not name a winner): on a 512 MiB
heap with a 128 MiB live set and two allocating threads on an 8-core laptop, ZGC shows far shorter pauses but spends CPU in
concurrent threads and may lose some throughput; G1 shows pauses of a few milliseconds. The right reading of results is "what
trade does *this* workload on *this* machine make", never "which collector is better". Note that `GcWorkload`'s
`gc_pause_*` figures depend on MXBean names; names such as `ZGC Minor Pauses` and `G1 Concurrent GC` are expected but
UNVERIFIED, which is why the program prints every bean name and the GC log is the authoritative record.

### 9.4 Misconceptions

- "ZGC has no pauses." It has very short ones; and an *allocation stall* is a pause in effect.
- "A low-pause collector uses less CPU." The opposite: concurrent work costs CPU, so the total can be higher.
- "G1 is slow." It is the default because it balances throughput and pause time well for most services.

## 10. Other collectors and choosing

| Collector | Flag | Strategy | Typical use |
|---|---|---|---|
| Serial | `-XX:+UseSerialGC` | Single-threaded STW generational | Very small heaps, single-core containers, tiny tools |
| Parallel | `-XX:+UseParallelGC` | Multi-threaded STW generational, throughput-oriented | Batch jobs where pauses do not matter |
| G1 | `-XX:+UseG1GC` (default) | Region-based, mostly concurrent marking, STW evacuation | General services |
| ZGC | `-XX:+UseZGC` (`-XX:+ZGenerational` in 21) | Concurrent, load-barrier based | Latency-critical, large heaps |
| Shenandoah | `-XX:+UseShenandoahGC` (not in every vendor build) | Concurrent compaction with Brooks pointers or load barriers | Low-latency alternative to ZGC |
| Epsilon | `-XX:+UnlockExperimentalVMOptions -XX:+UseEpsilonGC` | No collection; fails when memory ends | Short benchmarks, GC-free testing |

Choosing, as a procedure (not folklore): (1) state the SLO (pause p99, throughput, footprint); (2) fix the allocation sites
that are wasteful, because no collector fixes a leak; (3) measure the default under production-like load; (4) change
one thing at a time; (5) repeat after JDK upgrades. That is the S01-03 workflow in miniature, run on a synthetic workload.

## 11. Java 21 collections internals

### 11.1 Overview and complexity

| Structure | Backing | Add | Get by index/key | Remove | Contains | Iteration order | Notes |
|---|---|---|---|---|---|---|---|
| `ArrayList` | `Object[]` | O(1) amortised at the end, O(n) in the middle | O(1) by index | O(n) | O(n) | Insertion | Contiguous, cache-friendly |
| `LinkedList` | Doubly linked nodes | O(1) at ends | O(n) | O(1) at a known node | O(n) | Insertion | Rarely the right choice; pointer chasing |
| `ArrayDeque` | Circular array | O(1) at both ends | n/a | O(1) at ends | O(n) | Insertion | Preferred queue and stack |
| `HashMap` | Bucket table of nodes or trees | O(1) expected | O(1) expected | O(1) expected | O(1) expected | None guaranteed | Not thread-safe |
| `LinkedHashMap` | `HashMap` plus doubly linked list | O(1) | O(1) | O(1) | O(1) | Insertion or access order | Used for the LRU cache |
| `TreeMap` | Red-black tree | O(log n) | O(log n) | O(log n) | O(log n) | Sorted by key | Range queries |
| `PriorityQueue` | Binary heap in an array | O(log n) | peek O(1) | poll O(log n) | O(n) | Not sorted | Used for top-k |
| `ConcurrentHashMap` | Table, CAS and per-bin locks | O(1) | O(1), lock-free reads | O(1) | O(1) | None | Thread-safe |
| `CopyOnWriteArrayList` | Array copied on each write | O(n) | O(1) | O(n) | O(n) | Insertion | Read-mostly lists |
| `List.of`, `Set.of`, `Map.of`, `List.copyOf` | Compact immutable implementations | n/a | O(1) or O(n) | unsupported | varies | `List` insertion; `Set` and `Map` order randomised per JVM run | Null-hostile |

### 11.2 ArrayList

- Backing array grows by about 1.5 times (`oldCapacity + (oldCapacity >> 1)`) when full; the first add to a default list
  allocates 10 slots. `new ArrayList<>(n)` avoids resizing, which `CatalogSnapshot`, `SyntheticData` and `CatalogStore` do.
- `get(i)` is a bounds check plus an array read. Iteration is cache-friendly (the references are contiguous; the objects they
  point to are not necessarily).
- `modCount` makes iterators *fail-fast*: structural modification during iteration throws `ConcurrentModificationException`
  on a best-effort basis, not a thread-safety mechanism.
- `subList` is a view, not a copy: it keeps the parent alive and breaks if the parent is structurally modified. The code
  copies the page with `List.copyOf(sorted.subList(from, to))` precisely to avoid exposing the view.
- Sorting objects uses TimSort (stable merge sort variant, O(n log n), near O(n) on already ordered runs); sorting primitive
  arrays uses dual-pivot quicksort.

### 11.3 HashMap

- Table length is a power of two (default 16, load factor 0.75). The index is `(n - 1) & hash` where `hash = h ^ (h >>> 16)`
  mixes high bits into low bits. Resizing doubles the table and splits each bin into a low and a high list without recomputing
  hashes, preserving relative order.
- Collisions chain in a linked list; a bin with at least 8 entries in a table of at least 64 slots is converted to a red-black
  tree (back to a list at 6 or fewer), bounding the worst case at O(log n) for keys with poor hashing but comparable.
- A node is 32 bytes (header 12, hash 4, key 4, value 4, next 4, padded); a lookup costs a hash (a `String` caches its hash
  in a field after the first use), an array read and typically one `equals`.
- `new HashMap<>(Math.max(16, size * 2))` as in `CatalogSnapshot` pre-sizes the table (rounded up to the next power of two,
  32,768 for 10,000 books) so no resize occurs while building.
- Iteration order is unspecified and may change between versions and runs; code that depends on it is wrong. The project
  never iterates a `HashMap` to produce output (the index iteration builds arrays whose order comes from `books` order).
- Not thread-safe: concurrent mutation can corrupt it. The project builds each `HashMap` inside a constructor and never
  mutates it afterwards (section 12).
- Keys must have stable `hashCode`/`equals`; mutating a key after insertion loses the entry. `Book` is a record: its
  `equals` and `hashCode` cover all components (used by `SyntheticDataTest#generationIsDeterministic` to compare lists).

### 11.4 LinkedHashMap as an LRU cache

`new LinkedHashMap<>(16, 0.75f, true)` orders entries by *access*: every `get` and `put` of an existing key moves the entry to
the tail (most recently used). After inserting a new mapping the map calls `removeEldestEntry(eldest)`; returning `true`
removes the head, the least recently used entry. `BoundedRecommendationCache` overrides it to evict when `size()` exceeds
`maxEntries` and counts evictions. Two consequences for correctness:

1. In access-order mode `get` is a *structural modification* (it re-links the entry), so even readers need exclusion; hence
   every method of the cache is `synchronized`. A read-write lock would not help because reads mutate.
2. Updating an existing key does not call `removeEldestEntry` (it is not an insertion), so the size cannot grow by overwriting.

Test coverage: `RecommendationCacheTest#boundedCacheEvictsTheLeastRecentlyUsedEntry`, `#aGetRefreshesRecency`,
`#concurrentPutsNeverExceedTheBound`.

Production-grade alternatives (not demonstrated): Caffeine (Window TinyLFU admission, segmented, size by weight, expiry,
asynchronous maintenance), a striped lock design, or a distributed cache (Redis) with TTL and eviction policies. Week 13
returns to caching.

### 11.5 PriorityQueue as a bounded top-k

A binary min-heap stored in an array: `add` sifts up, `poll` sifts down, both O(log n); `peek` is O(1). To keep the best `k`
of N items, keep a heap of the `k` best seen so far whose head is the *worst* kept item; a new item enters only if it beats
the head. `RecommendationService.topBooks` does exactly this with `worstFirst` (lowest score first, and for equal scores the
higher id first). Cost: O(N log k) worst case, but most candidates lose to the head after one comparison, so typical cost is
close to N comparisons plus N allocations of the small `Scored` record. The final sort of at most `k` items is O(k log k).
Sorting all N would cost O(N log N) and allocate more.

### 11.6 ConcurrentHashMap, CopyOnWriteArrayList

`ConcurrentHashMap` (since Java 8): lock-free reads using volatile reads; writes use CAS into an empty bin or `synchronized` on the
bin's first node; the table resizes cooperatively; `size()` is approximate under concurrency (sum of striped counters).
`null` keys and values are forbidden. `computeIfAbsent` must not modify the map from the mapping function. It is the right
tool for a shared mutable map; the project does not need one because the shared structure is immutable.

`CopyOnWriteArrayList` copies the array on every write and gives iterators a snapshot. It is the same *idea* as the project's
catalogue snapshot at a smaller scale: readers never block, writers pay O(n).

### 11.7 Immutable and unmodifiable collections

| Factory | Copy? | Immutable? | Null elements | Notes |
|---|---|---|---|---|
| `List.of(...)`, `Set.of(...)`, `Map.of(...)` | Yes (compact internal classes) | Yes | Rejected | `Set` and `Map` iteration order is randomised per run |
| `List.copyOf(c)`, `Map.copyOf(m)` | Copies unless `c` is already immutable | Yes | Rejected | Used for the books list, customers, page results |
| `Collections.unmodifiableList/Map/Set(c)` | **No**, a read-only *view* | No: changes to the backing collection show through | Allowed | Used in `CatalogSnapshot` over maps that no one else references |
| `Stream.toList()` | Yes | Yes (unmodifiable list) | Allowed | Used in tests |
| Records | n/a | Shallow: components are final but may be mutable | n/a | `CachedRecommendation` holds a `byte[]` that is mutable and compared by identity |

`Collections.unmodifiableMap(ids)` in `CatalogSnapshot` is safe only because the local variable `ids` is never touched after
the constructor; an unmodifiable *view* of a map someone else still mutates is not immutable. That subtlety is why the class
documents "nothing here is mutated after construction".

### 11.8 Sequenced collections (new in Java 21)

Java 21 adds `SequencedCollection`, `SequencedSet` and `SequencedMap` (JEP 431): uniform `getFirst`, `getLast`, `addFirst`,
`removeLast`, and `reversed()` views for `List`, `Deque`, `LinkedHashSet`, `LinkedHashMap`, `TreeSet`. `LinkedHashMap` also gains
`firstEntry`, `pollFirstEntry`, `putFirst`. The project does not use them (its LRU relies on `removeEldestEntry`); they
make an insertion-ordered or LRU structure easier to inspect and are a Java 21 feature to know. Not demonstrated.

### 11.9 ArrayList versus HashMap: access pattern decides

| Operation | ArrayList | HashMap | Winner |
|---|---|---|---|
| Fetch by position | O(1) | not applicable | ArrayList |
| Find by key (unsorted) | O(n) scan with `equals` | O(1) expected | HashMap for large n |
| Iterate all | O(n), contiguous | O(capacity + n), scattered | ArrayList |
| Insert in the middle | O(n) shift | O(1) | HashMap if order is irrelevant |
| Memory per element | 4 bytes (reference) | 32-byte node plus key and value | ArrayList |
| Ordered output | Natural | Needs sorting or `LinkedHashMap` | ArrayList |

`LookupBenchmark` times three patterns on 10,000 books: `arraylist_scan` (find by SKU, scanning ~5,000 books on average),
`hashmap_get`, and `arraylist_index` (fetch by position). Predicted shape (ESTIMATE, not measured): the scan costs tens of
microseconds per lookup (each comparison dereferences a `Book`, then its `String`, then the bytes: three dependent loads that
are cache-unfriendly), the map lookup tens of nanoseconds, and indexed access a few nanoseconds. The crossover where a scan
beats hashing is a very small `n` (tens of elements), and it moves with key type and cache behaviour. The honest lesson of
S01-09 is the *pattern* ("choose by access pattern") and the pitfalls of hand-timing, not the ratio.

## 12. Immutability and the Java Memory Model

### 12.1 Why a memory model exists

Compilers and CPUs reorder and cache. Without rules, one thread might never see another thread's write, or see a write to
`b` before the earlier write to `a`. The Java Memory Model (JMM, JLS chapter 17) defines which executions are legal. Its core is
the **happens-before** relation: if action A happens-before action B, then A's effects are visible to B and A is ordered
before B. Without a happens-before edge, a read may return a stale or an out-of-order value: a **data race**.

### 12.2 Happens-before sources

| Source | Edge |
|---|---|
| Program order | Within one thread, earlier actions happen-before later ones |
| Monitor | `unlock` of a monitor happens-before every later `lock` of the same monitor |
| `volatile` | A write to a volatile variable happens-before every later read of it |
| Thread start and join | `Thread.start()` happens-before the new thread's actions; a thread's actions happen-before `join()` returns |
| Class initialisation | Completion of static initialisation happens-before first use of the class |
| `final` fields | See 12.4: a special guarantee |
| `java.util.concurrent` | Hand-offs through executors, queues, futures, latches, `ConcurrentHashMap` give edges |

Atomicity is a different property: a `volatile long` read or write is atomic and visible, but `count++` on a volatile is a
read-modify-write and is not atomic. Visibility, ordering and atomicity must each be provided.

### 12.3 What the project does

```text
Writer (admin import, under synchronized):      Reader (any request thread):
  build new CatalogSnapshot completely            CatalogSnapshot s = store.snapshot();   // volatile read
  snapshot = next;            // volatile write    s.books(), s.postings(...), s.byId(...)
```

`CatalogStore.snapshot` is a `volatile` reference. Everything the writer did while building `next` (program order) happens-before
the volatile write; the volatile write happens-before the reader's volatile read that sees it; therefore the reader sees every
field of the snapshot fully initialised (transitivity). A reader that reads the field once and uses that local for the whole
request (as `BookController` and `RecommendationService` do) sees one consistent version.

### 12.4 Final fields and safe publication

For an object whose fields are all `final`, the JMM guarantees that any thread that obtains a reference to the object (even
through a data race) sees the final fields as they were at the end of the constructor, and everything reachable through them as
it was at that point, provided `this` did not escape during construction. `Book`, `Customer`, `CatalogSnapshot` and the response
records are such classes. The project still publishes through a `volatile`, which is belt and braces and is required to make a
*new* snapshot visible at all (the final-field rule makes a visible snapshot safe, not the visibility of the reference).

Unsafe publication example (not in the code): storing a reference in a plain static field read by another thread without
synchronisation: the other thread may see `null` forever, or a partially constructed non-final object. On the strongly ordered
x86 architecture such bugs often hide; on **Apple Silicon (ARM64, a weaker memory model)** reordering is more visible, a
practical reason to rely on the JMM rules, not on "it works on my laptop".

Safe publication idioms: a static initialiser, a `volatile` or `AtomicReference` field, a field guarded by a lock,
`final` fields of an immutable object, or hand-off through a concurrent collection.

### 12.5 Immutability

An immutable object cannot change after construction: all fields final, no mutators, no escaping mutable internals. Benefits:
thread-safe without locks, safe to share and cache, easy to reason about, safe as hash keys. Costs: changes require creating a
new object (garbage and copying), and large structures need *structural sharing* (persistent data structures) to avoid O(n)
copies, which the JDK does not ship.

| Level | Example in the project | Caveat |
|---|---|---|
| Shallowly immutable | `Book` (record of primitives, `String`s, enum) | Safe: all components immutable |
| Deeply immutable | `CatalogSnapshot` | Safe because every internal collection is built privately, never exposed mutably; `int[]` posting arrays are returned by `postings(token)` and *could* be mutated by a caller (a convention, not enforced) |
| Looks immutable, is not | `CachedRecommendation` | Record with `byte[] padding`: the array is mutable and `equals` compares it by identity |
| Mutable by design | The caches | Guarded by `synchronized` |

The `int[]` from `postings` is a real weakness of the immutability claim: `IndexedBookSearch` never writes to it, and the type
system cannot prevent a future caller from doing so. A defensive copy would cost O(posting length) per query, which is the
trade-off ADR-004 accepts by convention.

### 12.6 Copy-on-write snapshot as a concurrency pattern

| Property | Snapshot swap (this project) | `ReadWriteLock` | Mutate in place with `ConcurrentHashMap` |
|---|---|---|---|
| Reader cost | One volatile read | Lock acquire, possible blocking | Lock-free reads |
| Writer cost | Rebuild everything, O(N) | Lock then mutate | O(1) per change |
| Consistency across several structures | Perfect (all or nothing) | Perfect inside the lock | Not across multiple maps |
| Memory | Two copies briefly | One copy | One copy |
| Best when | Read-mostly, writes rare, multi-structure consistency needed | Moderate writes | Frequent small updates |

Invariant INV-15 (a reader never sees a half-applied import) follows from the volatile swap; there is no stress test for it
yet (pending test in [10](10-TESTING.md)). Failure mode to consider: if two writers were not serialised, both could build from
the same base and one would silently lose the other's rows ("lost update"); `synchronized` on `importCsv` prevents it.

### 12.7 Misconceptions

- "`volatile` makes the object thread-safe." It makes the *reference* visible and ordered; the object's own fields need
  their own rules (here, immutability).
- "`synchronized` is slow." Uncontended locks are cheap (biased locking was removed in later JDKs, thin locks remain); the cost
  is contention, which S01-05 shows.
- "Immutable means no allocation problems." Copy-on-write converts write cost into allocation and GC cost.
- "`final` makes a collection immutable." `final List<X> xs` forbids reassigning `xs`, not mutating the list.

## 13. Threads, locks and virtual threads

### 13.1 Platform threads and thread states

A platform thread is a thin wrapper over an OS thread, with its own stack. States seen in a thread dump:

| State | Meaning | Typical cause |
|---|---|---|
| `RUNNABLE` | Running or ready to run (also blocked in native I/O) | CPU work, socket reads |
| `BLOCKED` | Waiting to enter a `synchronized` block held by another thread | Monitor contention (S01-05) |
| `WAITING` | Waiting indefinitely (`Object.wait`, `LockSupport.park`, `join`) | Idle pool threads, `Condition.await` |
| `TIMED_WAITING` | Waiting with a timeout (`sleep`, timed `wait`) | `Thread.sleep(holdMs)` inside the lab monitor |
| `NEW`, `TERMINATED` | Lifecycle ends | rare |

In `LabController.contend` the thread that owns the monitor is in `Thread.sleep`, so it is `TIMED_WAITING` while *holding* the
lock; threads waiting to enter are `BLOCKED` with a line `waiting to lock <0x...>` and the owner is named by `locked <0x...>`.
Throughput through one monitor held for `holdMs` is at most `1 / holdMs` per second regardless of callers: 150 ms gives about
6.7 requests per second (Little's Law style bound, ILLUSTRATIVE; the scenario asserts only that BLOCKED threads exist).

### 13.2 Monitors and `synchronized`

Every object has a monitor. `synchronized` provides mutual exclusion plus the happens-before edges of section 12. HotSpot uses
lightweight locking when uncontended and inflates to a heavyweight monitor under contention. Locks held across blocking calls
(sleep, I/O) are the classic scalability bug: the BookNest cache holds its monitor only for O(1) map operations, never across
the O(N) scoring, which is deliberate (the compute happens between `get` and `put`, outside the lock, at the price of
duplicate computation on concurrent misses).

### 13.3 Thread pools and sizing

Tomcat's executor creates up to `server.tomcat.threads.max` (200) threads, with `accept-count` (100) queued connections beyond
`max-connections` (8,192) and a connection backlog. For CPU-bound work, more threads than cores add context switching, not
throughput; for I/O-bound work, threads are needed to cover waiting time (Little's Law: threads = throughput x service time).
BookNest's endpoints are CPU-bound on in-memory data, so concurrency beyond the number of cores mostly adds queueing, which is
why the load scenarios use 4 to 8 users.

### 13.4 Virtual threads (Java 21)

Virtual threads (JEP 444, final in 21) are lightweight threads scheduled by the JVM onto a small pool of carrier platform
threads (by default as many as there are cores). When a virtual thread blocks in an operation the JDK has made
continuation-aware (socket I/O, `Thread.sleep`, `LockSupport.park`, `java.util.concurrent` locks) it unmounts and its carrier
runs another one; blocking is cheap, so a thread per request scales to very many concurrent waiting requests.

| Aspect | Platform threads | Virtual threads |
|---|---|---|
| Creation cost | High (OS thread, MiB-scale stack reservation) | Low (heap-allocated stack chunks) |
| Count | Thousands | Millions possible |
| Blocking I/O | Occupies an OS thread | Unmounts; carrier is reused |
| CPU-bound work | Same | Same: no speed-up |
| `synchronized` and blocking inside | Blocks the OS thread | **Pins** the carrier in Java 21 to 23 (JEP 491 relaxes this in Java 24) |
| Thread dump | `jcmd PID Thread.print` shows them | Not shown by `Thread.print`; use `jcmd PID Thread.dump_to_file -format=json` |

Implications: `--vthreads` (sets `spring.threads.virtual.enabled=true`) changes how request threads are created but cannot
speed up CPU-bound searches, cannot add database capacity (there is none here) and does not remove the `/lab/contend`
bottleneck; with a blocking call inside `synchronized`, carriers are pinned and the effect can be worse than platform threads.
S01-05's thread-dump script offers `--json` precisely because virtual threads are invisible to the plain dump. The
`server.tomcat.threads.max` limit stops bounding concurrency in that mode (UNVERIFIED for Boot 4, check C-16). The
comparison is specified in [18](18-TECHNOLOGY-COMPARISONS.md) and has no asserted outcome.

### 13.5 Misconceptions

- "Virtual threads make my service faster." They help when many threads wait on I/O; BookNest does not.
- "More threads, more throughput." Past the saturation point, queueing and context switching reduce it.
- "A thread dump shows what is slow." It shows what threads were doing at one instant; take several, a few seconds apart.

## 14. Profiling and diagnostics

### 14.1 Sampling versus instrumentation

| Approach | How | Overhead | Bias |
|---|---|---|---|
| Sampling | Periodically capture the stacks of running threads | Low and tunable | Statistical; misses very short methods; safepoint-bias in old tools |
| Instrumentation | Insert code at method entry and exit | High | Distorts what it measures |
| Event-based | JVM emits events (allocation, GC, locks) | Low | Needs the right events enabled |

Java Flight Recorder (JFR) is event based inside the JVM with a sampling profiler for CPU: it does not wait for safepoints to
take samples, which avoids the classic safepoint bias of older profilers. Defaults (UNVERIFIED on your build): execution samples
every 20 ms in `default` settings and every 10 ms in `profile` settings (the settings `start.sh` uses), a maximum stack
depth of 64 frames (deeper stacks are truncated at the *caller* end, so leaf frames such as `LinearBookSearch.search` are kept),
and throttled allocation sampling.

### 14.2 JFR events used here

| Event | Meaning | Used by |
|---|---|---|
| `jdk.ExecutionSample` | Sampled stack of a thread running Java code | S01-04, `jfr-hotspots.sh cpu` |
| `jdk.ObjectAllocationSample` | Throttled sample of allocations that fill or bypass a TLAB, with class and stack | S01-06, `jfr-hotspots.sh alloc` |
| `jdk.GarbageCollection`, `jdk.GCPhasePause` | Collections and pauses | Read with `jfr print` by hand |
| `jdk.JavaMonitorEnter` | Time spent entering a contended monitor | Suggested in S01-05's production adaptation |
| `jdk.VirtualThreadPinned` | A virtual thread pinned its carrier | Useful with `--vthreads` |
| `jdk.Compilation`, `jdk.Deoptimization` | JIT activity | Optional |

A recording started with `-XX:StartFlightRecording=filename=...,settings=profile,dumponexit=true` is written when the JVM
exits normally, including on SIGTERM (a shutdown hook runs) but **not** on SIGKILL, which is why `stop.sh` sends SIGTERM
first and waits 25 seconds before SIGKILL (check C-20). Tools: `jfr summary FILE` (events per type), `jfr print --events
jdk.ExecutionSample FILE` (what `jfr-hotspots.sh` parses with awk: the layout is JDK-version dependent, check C-05; note
that `jfr print` shows only the top 5 frames of each stack unless you pass `--stack-depth N`, which can hide
`LinearBookSearch.search` below its callees, [17](17-VERIFICATION.md) section 8 item 1),
`jfr print --json`, JDK Mission Control for flame graphs and an automated analysis.

**Security:** a recording includes system and environment information events (for example `jdk.InitialEnvironmentVariable`),
so the per-run admin token can appear inside a `.jfr` file. Treat recordings like secrets, delete them when finished, share
them only after review (check C-13; ADR-008, ADR-011).

### 14.3 Reading a CPU profile

- *Self time* of a frame is samples where it is the top frame: where the CPU was actually executing.
- *Inclusive (total) time* counts samples where it appears anywhere in the stack: which call tree is responsible.
- A flame graph stacks frames by caller; width is proportional to samples. A wide `LinearBookSearch.search` with `Tokens.of`
  and `String.substring`/`toLowerCase` above it is the expected shape in S01-04 (PREDICTED).
- `jfr-hotspots.sh cpu` prints the top 15 self frames and the top 15 `com.senior.booknest.*` frames present anywhere in sampled
  stacks. Because `jfr print` truncates each stack (default depth 5), the "present anywhere" view only covers the printed frames
  (known defect, [17](17-VERIFICATION.md) section 8 item 1); inspect with `jfr print --stack-depth 64` when in doubt.
- Profile what matters: warm the JVM first, use realistic data and concurrency, and compare before and after on the same
  workload.

### 14.4 `jcmd` commands worth knowing

| Command | Purpose | Used by |
|---|---|---|
| `jcmd PID Thread.print` | Platform thread dump | `thread-dump.sh` |
| `jcmd PID Thread.dump_to_file -format=json FILE` | Thread dump including virtual threads | `thread-dump.sh --json` |
| `jcmd PID GC.run` | Request a full GC (like `System.gc()`) | `lib.sh heap_used_mib` |
| `jcmd PID GC.class_histogram` | Instance counts and bytes per class | S01-01 evidence (documented, not scripted) |
| `jcmd PID GC.heap_dump FILE` | Heap dump (sensitive, large) | not scripted |
| `jcmd PID VM.flags`, `VM.command_line`, `VM.system_properties` | Effective flags and properties; **system properties and command lines can reveal secrets** | not scripted |
| `jcmd PID JFR.start`, `JFR.dump`, `JFR.stop` | Control recordings on a running JVM | not scripted (the project starts JFR on the command line) |
| `jcmd PID Compiler.codecache`, `VM.native_memory` | Code cache and native memory | not scripted |
| `jcmd -l` | List local JVMs | troubleshooting |

`jstat -gcutil PID 1000` prints live generation occupancy and collection counts once a second (not used).

### 14.5 GC logs

Unified logging (`-Xlog`) replaced older flags in Java 9. `-Xlog:gc*:file=F:time,uptime,level,tags` writes all GC tags with
timestamps, uptime, level and tag decorations. Useful tags: `gc` (one line per collection), `gc+heap+exit` (heap at exit),
`gc+phases`, `safepoint`. The `gc-compare.sh` summary counts `Pause...ms` lines, and warns that bean-derived and log-derived
counts are collector-specific.

### 14.6 Heap histograms and heap dumps

A histogram answers "which classes hold the bytes": in S01-01 under the leaky cache expect `byte[]` (the 64 KiB paddings) and
`CachedRecommendation` counts near the number of distinct sessions; under the bounded cache near 500. A heap dump plus a heap
analyser (Eclipse MAT, VisualVM) shows *dominators* and *paths to GC roots*: who keeps an object alive. Dumps contain all
object data, so they can contain secrets; `OomDrill` writes one under `.run/oom-drill/` and the scripts remind you to delete it.

### 14.7 Diagnostic method (USE and the four questions)

For each resource (CPU, memory, threads, locks, I/O) check Utilisation, Saturation and Errors. Then ask: is the process
CPU-bound (execution samples dominated by application frames), GC-bound (GC log shows frequent or long collections, heap after
GC high), lock-bound (BLOCKED threads, low CPU, flat throughput as concurrency rises), or I/O-bound (threads waiting in
socket reads, not applicable here)? The scenarios map one to one: S01-04 CPU, S01-02 and S01-03 GC, S01-05 lock, S01-01
and S01-08 memory.

### 14.8 Not demonstrated

async-profiler (wall-clock and native profiling), eBPF tools, continuous profiling in production, distributed tracing,
Micrometer dashboards (Week 20).

## 15. Benchmarking pitfalls

`LookupBenchmark` is a hand-written harness (ADR-009). It illustrates how a benchmark can mislead:

| Pitfall | Mechanism | Mitigation in `LookupBenchmark` | Mitigation JMH adds |
|---|---|---|---|
| Cold start | Interpreter, class loading, JIT not yet done | One discarded round, several measured rounds | Forked JVMs, warm-up iterations, run-until-stable |
| Dead-code elimination | JIT removes computations whose result is unused | Accumulates `a`, `b`, `c` into a printed `checksum` | `Blackhole` |
| Constant folding | Inputs known at compile time are folded | Keys come from an array computed at run time | `@State` and non-final fields |
| On-stack replacement | A hot loop in `main` is compiled mid-run with a different shape from a normal method | Not mitigated | Benchmark methods are called repeatedly |
| Timer granularity | `System.nanoTime()` has overhead and resolution of tens of ns | Times 2,000 lookups in one batch and divides | Calibrates automatically |
| GC and other noise | A collection inside the timed region | Several rounds, min, mean and max reported | Statistical reporting, GC profiler |
| Frequency scaling and throttling | Laptop clocks change with temperature and power | Repeat runs; discussed in [11](11-PERFORMANCE.md) | Same limitation |
| Order effects | The first phase warms code that helps the next | Fixed order (scan, hash, index) | Separate benchmarks, forks |
| Integer division of ns per lookup | `(t - t0) / lookups` truncates; a 2 ns operation may print as 1 or 2 | Documented as indicative | Throughput and average-time modes |

Conclusion: the printed `note=indicative only` is a statement, not decoration. Treat ratios as orders of magnitude.

## 16. Algorithmic complexity

### 16.1 Notation and reading it

Big-O describes growth, not speed: `O(n)` with a large constant can lose to `O(n log n)` with a tiny one for realistic `n`.
Amortised O(1) (ArrayList append) hides occasional O(n) resizes. Space complexity matters equally on a bounded heap. Cache
locality (contiguous arrays versus pointer chasing) often dominates constants at `n` of thousands.

### 16.2 Cost of each algorithm in the project

Let N be the number of books (10,000 by default), m the number of matches, k the recommendation limit (at most 50), w the
number of query tokens, L the length of a book's text, p_i the posting-list sizes.

| Operation | Algorithm | Time | Extra space | Where |
|---|---|---|---|---|
| Linear search | Tokenise every book's text, `containsAll` | O(N x (L + t x w)) plus O(m log m) sort | O(t) tokens per book per query, garbage | `LinearBookSearch` |
| Indexed search | Intersect sorted posting lists, smallest first | O(sum p_i) for matching (two-pointer merge), then O(m log m) sort, plus genre filter O(m) | O(min p_i) arrays | `IndexedBookSearch` |
| Empty query | Scan all books, filter genre, sort | O(N + m log m) | O(m) | both |
| Page slice | `subList` then `List.copyOf` | O(page) | O(page) | `SearchOrdering.page` |
| Recommendation (miss) | Score every book, bounded min-heap | O(N log k) worst, close to O(N) typical | O(k) heap plus N small records | `RecommendationService` |
| Recommendation (hit) | `LinkedHashMap.get` under a lock | O(1) | none | cache |
| Bounded cache `put` | `LinkedHashMap.put` plus eviction | O(1) amortised | entry size | `BoundedRecommendationCache` |
| Snapshot build | Copy list, build id map, SKU set, token postings | O(N x L) | O(N) plus index | `CatalogSnapshot` |
| Import | Tokenise CSV, validate rows, rebuild snapshot | O(bytes) plus snapshot build O(N + accepted) | O(rows) | `CsvImporter`, `CatalogStore` |
| Tokeniser | Single pass with `substring` and `toLowerCase` | O(length) | O(tokens) | `Tokens` |
| Lookup benchmark scan | Sequential search | O(N) per lookup | none | `LookupBenchmark` |

### 16.3 What the data teaches (derived from the generator; ILLUSTRATIVE)

The synthetic titles come from four templates: `The <adjective> <noun>`, `<noun> of the <place>`, `A <adjective> <noun> in
<place>` and `<adjective> <noun> and the <other noun>`, each used for a quarter of the books. The word `the` therefore appears
in three templates, about three quarters of the catalogue (roughly 7,500 of 10,000 books), whereas `of` appears only in the
second template (a quarter). Authors come from ten first names and ten last names. In total the catalogue has only on the
order of seventy distinct tokens, so posting lists are *long*: single-word queries match hundreds or thousands of books.

Consequences:

- **The index helps most for selective, multi-word queries** such as `garden river` (small lists to intersect, few matches to
  sort). The linear engine always pays for N tokenisations per query.
- **For broad queries the index advantage shrinks**: for `the`, m is about 7,500 and the O(m log m) sort of matches plus
  copying dominates both engines. The empty query is a full scan plus sorting all 10,000 books in both ([17](17-VERIFICATION.md)
  section 8 item 11). This is why S01-04
  asserts only `indexed >= linear` and uses `garden river`.
- A realistic catalogue has many more distinct tokens with a skewed distribution; the code comment notes that heavily skewed
  lists could use binary search or galloping instead of the two-pointer merge.
- Sorting all matches only to return 20 is wasteful when m is large: a bounded heap (as the recommender uses) or a precomputed
  rating order would give O(m log 20). A deliberate simplification kept so both engines share one ordering.

ILLUSTRATIVE per-query order of magnitude (ESTIMATE, to be checked against your S01-04 run): linear, a few milliseconds of CPU
per query (10,000 books x a few hundred nanoseconds of tokenising and allocating); indexed for `garden river`, tens of
microseconds. A ratio of one to two orders of magnitude is plausible; none is asserted.

### 16.4 Little's Law (the bridge to performance)

`L = lambda x W` for a stable system: average number in the system equals arrival rate times average time in the system.
Closed-model example (ILLUSTRATIVE, not a measurement): 4 virtual users, 20 ms per request, gives at most 4 / 0.020 = 200
requests per second. With one lock held 150 ms per request, throughput is capped near 6.7 per second whatever the
number of users. Full treatment: [11](11-PERFORMANCE.md) and [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md).

## 17. Caches, leaks and OutOfMemoryError

### 17.1 Cache fundamentals

A cache trades memory for repeated computation. Properties that decide whether it helps: hit ratio, cost of a miss, key
cardinality, entry size, invalidation, and concurrency. Policies: LRU (evict least recently used, simple, vulnerable to
scans), LFU (frequency), TinyLFU or Window-TinyLFU (Caffeine: admission by frequency sketch, near-optimal hit ratios), FIFO,
random, TTL (time based), size-weighted. Cache problems: *stampede* (many misses for the same key at once), *hot key*,
*stale data*, *cold start*, *poisoning/churn* (an attacker or bug floods distinct keys and evicts useful entries).

### 17.2 Anatomy of the planted leak

The key is `version|customerId|limit|session`. `customerId` has 100 values, `limit` up to 50, `version` is bumped by imports, and
`session` is a client string of up to 64 characters of `[A-Za-z0-9_-]`: practically unbounded cardinality. Every new
`session` creates a new entry holding a `CachedRecommendation` (list of up to `limit` books plus a 64 KiB `byte[]`). The unbounded
`HashMap` never evicts, so the retained set grows linearly with distinct sessions: 3,000 sessions are about 188 MiB. The
fix has two parts: bound the cache (`BoundedRecommendationCache`) and remove client-controlled values of unbounded cardinality
from keys. Even the bounded cache remains vulnerable to *churn*: a client that sends endless distinct sessions evicts other
customers' entries (hit ratio falls, CPU rises) without growing memory ([17](17-VERIFICATION.md) section 8 item 12). [12](12-SECURITY.md) lists this residual risk;
a production fix would drop the `session` from the key or from the API entirely.

### 17.3 OutOfMemoryError family

| Message | Cause | First action |
|---|---|---|
| `Java heap space` | Live set exceeds the heap, or allocation faster than collection | Heap histogram and heap dump; find the dominator |
| `GC overhead limit exceeded` (Parallel collector) | More than about 98 percent of time in GC recovering under 2 percent | Same |
| `Metaspace` | Class metadata exhausted (class loader leak, dynamic proxies) | Class loader statistics |
| `unable to create native thread` | OS refuses another thread or stack | Thread count, `ulimit`, stack size |
| `Direct buffer memory` | Direct byte buffers exhausted | `-XX:MaxDirectMemorySize`, find who allocates |
| `Requested array size exceeds VM limit` | Array larger than about `Integer.MAX_VALUE` | Application bug |
| `Compressed class space` | Class pointer space exhausted | Rare |

An `OutOfMemoryError` is an `Error`, thrown on the allocating thread. Catching it is rarely sound in production (the heap may
still be full and other threads may fail), which is why `OomDrill` is a *controlled drill in a disposable JVM*: it catches
the error only to report, release the memory and print, and `-XX:+HeapDumpOnOutOfMemoryError` writes the dump at the moment
the error is created, even though it is later caught (check C-17). Production practice: `-XX:+HeapDumpOnOutOfMemoryError` to a
protected path and `-XX:+ExitOnOutOfMemoryError` (or `-XX:+CrashOnOutOfMemoryError`) so an orchestrator restarts the process
rather than leaving it half-alive. Neither exit flag is used here because the drill must survive to report.

### 17.4 Guard patterns

Budget memory before allocating (`OomDrill --guard`: stop at a budget derived from `Runtime.maxMemory()`), bound every queue
and cache by count and by bytes, cap request sizes (the 5 MiB body, 50,000-row and 200,000-book limits), alert on heap-after-GC
trend, and set admission limits. The guard in the drill allocates 256 KiB arrays (not humongous under G1) against a
quarter-heap budget: see section 8.3 for why the first version, with 1 MiB blocks and a half-heap budget, was unsafe in a
64 MiB heap.

### 17.5 A note on lab-tool retention

`GcWorkload` builds its live set in a local `ArrayList` (`live`), copies it into an `Object[]` (`liveArray`) and replaces
random elements of the array during the run, intending that replaced blocks die. The original `ArrayList` local variable
still references every original block for the duration of `main`, so the intended "old blocks die" behaviour is only partly
realised and the effective live set can approach twice the configured `--live-mb` once most blocks have been replaced
(suspected defect, low severity; the comparison between collectors remains valid because both collectors see the same
retention). Prefer `live = null` after the copy, or build the array directly.

## 18. Load and measurement concepts used by the tools

| Concept | Meaning | Where in Week 01 |
|---|---|---|
| Closed model | A fixed number of users each wait for a response before sending the next; offered load falls when the server slows | `LoadGenerator --users`; hides overload by construction |
| Open model | Requests arrive at a fixed rate regardless of the server | `LoadGenerator --mode open --rate` |
| Coordinated omission | A measurement flaw: a stalled system makes the generator stop sending, so slow periods are under-sampled | The open model measures latency from the *intended* send time and counts dropped arrivals as errors |
| Generator saturation | The load tool itself becomes the bottleneck | `generator_max_lag_ms` is printed in open mode |
| Percentiles | p50, p95, p99 of completed requests | Optimistic when requests were dropped (`percentiles_optimistic=true`) |
| Offered versus completed load | What was attempted versus what finished | `sent`, `measured_completed`, `throughput_rps`, `dropped` |
| Warm-up | Excluded period | `--warmup` |
| Concurrent users versus concurrent requests | Users think between requests; requests are what the server sees | Closed users have no think time here, so users equal concurrency |

The detailed workload design is in [11](11-PERFORMANCE.md); the tool's source is described in [06](06-CODE-WALKTHROUGH.md).

## 19. JVM flags reference (used and not used)

| Flag | Meaning | Used by the project? |
|---|---|---|
| `-Xms` / `-Xmx` | Initial and maximum heap | Yes, equal values in `start.sh`, `gc-compare.sh`, `oom-drill.sh` |
| `-XX:+UseG1GC` | G1 collector | Yes (explicit) |
| `-XX:+UseZGC -XX:+ZGenerational` | Generational ZGC (Java 21) | Yes, `--gc zgc` and `gc-compare.sh` |
| `-Xlog:gc*:file=...:time,uptime,level,tags` | Unified GC log | Yes |
| `-XX:StartFlightRecording=filename=...,settings=profile,dumponexit=true` | JFR from start-up | Yes |
| `-XX:+HeapDumpOnOutOfMemoryError`, `-XX:HeapDumpPath=` | Dump on OOM | Yes, `oom-drill.sh` only |
| `-XX:+ExitOnOutOfMemoryError`, `-XX:+CrashOnOutOfMemoryError` | End the process on OOM | No (recommended in production) |
| `-XX:MaxGCPauseMillis` | G1 pause goal | No (default 200 ms) |
| `-XX:MaxRAMPercentage`, `-XX:InitialRAMPercentage` | Heap as a share of container or host memory | No (needed in containers, ADR-013) |
| `-XX:+AlwaysPreTouch` | Commit heap pages at start | No |
| `-Xss`, `-XX:MaxMetaspaceSize`, `-XX:ReservedCodeCacheSize`, `-XX:MaxDirectMemorySize` | Non-heap limits | No |
| `-XX:NativeMemoryTracking=summary` | Track native memory | No (try it) |
| `-XX:+PrintCompilation`, `-XX:TieredStopAtLevel=1`, `-Xint` | JIT experiments | No (try them) |
| `-XX:+DisableExplicitGC` | Ignore `System.gc()` | No (it would defeat `GC.run`) |
| `-Xshare`, AppCDS flags | Class data sharing | No |
| `--enable-preview` | Preview features | No |

## 20. Common misconceptions (collected)

1. "Garbage collection means I cannot leak memory." Unintended reachability is a leak (section 7.1).
2. "The bigger the heap, the better." A larger heap lengthens some collections and hides leaks for longer; headroom beats size.
3. "More threads make it faster." Only for waiting work, and only up to saturation.
4. "Virtual threads speed up CPU work." They do not.
5. "`System.gc()` is harmless." It forces a full collection; used here only to measure live heap, never in production code.
6. "HashMap is always faster than ArrayList." Not for iteration, positional access, tiny `n`, or memory.
7. "O(1) beats O(n)." Only above some `n`, and cache effects can reverse it at small sizes.
8. "Micro-benchmarks tell the truth." Only with warm-up, dead-code protection and repeats (section 15).
9. "The profiler shows the slow request." It shows where CPU samples fall, not wall-clock waiting (use thread dumps, wall-clock profilers or JFR monitor events).
10. "A bounded cache cannot hurt." It can churn under hostile keys.
11. "ZGC is the newest so it is best." Choose by measurement and SLO.
12. "Heap used is the leak metric." Heap *after a full GC* is.
13. "Catching OutOfMemoryError makes the service resilient." Often it leaves it half-alive; restart instead.
14. "`volatile` fixes races on compound actions." It does not make `x++` atomic.
15. "Immutable objects are slow." Allocation is cheap on the JVM; the cost is copying large structures, which is why snapshots are rebuilt only on import.
16. "Spring makes the JVM do something special." Spring is ordinary Java: reflection, proxies, many classes. The JVM concepts apply unchanged.
17. "A laptop benchmark predicts production." It informs reasoning; [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 14 explains why it cannot prove capacity.

## 21. When to use and when not to (summary matrix)

| Technique | Use when | Avoid when |
|---|---|---|
| Immutable snapshot with volatile swap | Read-mostly state, writes rare, multi-structure consistency needed, state fits twice in memory briefly | Frequent small writes, very large state, writes must be incremental |
| Inverted index | Many reads, text or attribute filters, rebuild cost acceptable | Tiny data, constantly changing data, ranking by relevance (use a search engine) |
| Bounded LRU in-process cache | Expensive computation, hot subset, single process | Many replicas needing shared state, strict freshness, huge values |
| Leaky or unbounded cache | Never in production; lab only | Always |
| G1 | Default for services | Strict sub-millisecond pause needs, very small heaps (Serial) |
| Generational ZGC | Latency-sensitive, large heaps, spare cores | Tiny heaps and CPU-starved machines, batch throughput |
| Virtual threads | Many concurrent blocking I/O calls | CPU-bound work, `synchronized` around blocking calls (Java 21 pinning) |
| JFR | Always-on low-overhead profiling and one-off investigations | When the recording cannot be protected (it contains the environment) |
| Thread dump | Hangs, contention, thread leaks | Pure CPU questions (use CPU sampling) |
| Heap dump | Leaks and retention questions | When data is sensitive and cannot be controlled |
| Hand-written timing | Demonstrations, orders of magnitude | Decisions, regression gates (use JMH) |

## 22. Concept to project map

| Concept | Where in the code | Scenario | Test |
|---|---|---|---|
| Heap retention, heap after GC | `LeakyRecommendationCache`, `CachedRecommendation.padding`, `lib.sh heap_used_mib` | S01-01 | `RecommendationCacheTest#leakyCacheGrowsWithoutBound` |
| LRU, access-ordered `LinkedHashMap` | `BoundedRecommendationCache` | S01-01 | `RecommendationCacheTest#boundedCacheEvictsTheLeastRecentlyUsedEntry`, `#aGetRefreshesRecency` |
| Allocation rate, young GC | `LabController.allocate`, `GcWorkload` | S01-02, S01-03 | `BookNestApiTest#labEndpointsWorkAndEnforceTheirCaps` |
| G1 versus generational ZGC | `scripts/start.sh --gc`, `scripts/gc-compare.sh` | S01-03 | none |
| CPU hotspot, JFR sampling | `LinearBookSearch`, `Tokens`, `HotspotMath` | S01-04 | `SearchEquivalenceTest` (correctness only) |
| Monitor contention | `LabController.contend` | S01-05 | `BookNestApiTest#labEndpointsWorkAndEnforceTheirCaps` |
| Allocation profiling | `LabController.allocate` | S01-06 | none |
| Algorithmic equivalence | `IndexedBookSearch`, `LinearBookSearch`, `SearchOrdering`, `Tokens` | S01-07 | `SearchEquivalenceTest` |
| OutOfMemoryError, humongous arrays | `OomDrill`, `oom-drill.sh` | S01-08 | none |
| ArrayList versus HashMap | `LookupBenchmark` | S01-09 | none |
| Immutability, safe publication | `CatalogSnapshot`, `CatalogStore` | S01-10 (import) | `CsvImporterTest#storeBumpsTheVersionOnlyWhenSomethingIsAccepted` |
| Top-k with PriorityQueue | `RecommendationService.topBooks` | S01-01 (load) | `RecommendationServiceTest#resultsFollowTheDocumentedScoreAndTieBreak` |
| Open and closed load, coordinated omission | `LoadGenerator` | S01-01, S01-02, S01-04, S01-05, S01-06 | none |
| Class loading and fat jar | `target/booknest.jar`, `BookNestApplication` | all server scenarios | none |

## 23. What the project does not demonstrate

Explicitly absent (explained above but never executed or asserted):

- Class loading internals, class unloading, CDS, ahead-of-time compilation and native images.
- JIT tiers, inlining and deoptimisation (no flag is turned on to observe them).
- Metaspace, code cache and native memory exhaustion; Native Memory Tracking.
- Shenandoah, Parallel, Serial and Epsilon collectors; G1 tuning flags; evacuation failure (the scenarios do not provoke it
  deliberately).
- Container-aware heap sizing and cgroup limits (no containers); OOM kills by the operating system.
- A virtual-thread scenario with an asserted outcome (the switch exists and is compared in [18](18-TECHNOLOGY-COMPARISONS.md)).
- Lock-free structures other than a single volatile reference; `ConcurrentHashMap`, `CopyOnWriteArrayList`, atomics.
- Sequenced collections (Java 21), streams, records pattern matching, structured concurrency (preview).
- Stress tests for the memory model on weakly ordered hardware.
- async-profiler, wall-clock profiling, continuous profiling, distributed tracing.
- A real search engine, a real cache library, persistence.
- Cache stampede protection, TTLs, byte-weighted bounds.

## 24. Self-check questions

Answer without looking back; answers are in the sections cited.

1. Why is "heap used right now" a poor leak metric, and what do you measure instead? (7.4)
2. Why does a 1 MiB `byte[]` in a 64 MiB G1 heap cost 2 MiB, and what does that do to `OomDrill --guard`? (8.3)
3. Why must every method of the LRU cache be `synchronized`, including `get`? (11.4)
4. Which happens-before edges make a reader see a fully built snapshot? (12.3)
5. Why does the open-model load generator measure latency from the intended send time? (18)
6. Why does the index help less for the query `the` than for `garden river`? (16.3)
7. What is the difference between `volatile` and `final` for publication? (12.4)
8. Why do virtual threads not help `/lab/contend`? (13.4)
9. Name three things in a `.jfr` file or heap dump that make it sensitive. (14.2, 14.6)
10. Which JDK flag combination selects generational ZGC in Java 21, and what happens with only `-XX:+UseZGC`? (9.2)
11. Why can adding a virtual-thread executor not add database capacity, in general? ([CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) and [18](18-TECHNOLOGY-COMPARISONS.md))
12. Which part of the leak fix is the bound, and which part is the key? (17.2)
