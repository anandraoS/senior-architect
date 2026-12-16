# Build Java collections, concurrency tools and pools from scratch

Start with the [hash map](../custom-implementations/src/CustomHashMap.java) and [linked list](../custom-implementations/src/CustomLinkedList.java). The [cache](../custom-implementations/src/CustomCache.java) combines them. Follow a cache hit in IntelliJ to see how a key lookup moves an existing node to the front without searching the list.

Use JDK 21 and Bash from the repository root. Only exercise 13 and the full suite need Docker Desktop and the existing Week 02 PostgreSQL setup. Maven fetches the PostgreSQL JDBC driver on a cache miss.

```bash
bash custom-implementations/run.sh 1
bash custom-implementations/run.sh 2
bash custom-implementations/run.sh 3
bash custom-implementations/run.sh test
```

A number selects a single exercise. The test command runs all 15 with explicit assertions. Compiled classes stay under the ignored .run directory. In IntelliJ mark custom-implementations/src as Sources Root and run [Exercises](../custom-implementations/src/Exercises.java) with a number as its program argument.

## Pick an exercise

1. [Hash map](../custom-implementations/src/CustomHashMap.java) — Force 100 keys into one bucket. Break in grow and watch how the original next pointer is saved before relinking. Average lookup is O(1) with well-distributed hashes. A single long chain costs O(n).
2. [Doubly linked list](../custom-implementations/src/CustomLinkedList.java) — Remove the last element and reuse the list. Both endpoints must return to null. End operations and removal by handle cost O(1). Indexed access walks from the nearer end.
3. [Redis-style cache](../custom-implementations/src/CustomCache.java) — Observe LRU eviction, expiration and concurrent increments. A fake clock makes the TTL boundary reproducible.
4. [Dynamic array](../custom-implementations/src/CustomArrayList.java) — Trace doubling, shifting and clearing the unused reference. Appends are amortized O(1). Middle removal costs O(n).
5. [Hash set](../custom-implementations/src/CustomHashSet.java) — Deduplicate order IDs using map keys and one shared Boolean value.
6. [Stack](../custom-implementations/src/CustomStack.java) — Undo the last operation first. Push and pop at the head in O(1).
7. [Queue](../custom-implementations/src/CustomQueue.java) — Add at the tail and remove from the head in O(1).
8. [Min heap](../custom-implementations/src/CustomMinHeap.java) — Step through parent and child swaps. Minimum lookup costs O(1), insertion and removal O(log n).
9. [Trie](../custom-implementations/src/CustomTrie.java) — Distinguish a shared prefix from a complete word. Each UTF-16 code unit takes one child lookup.

10. [Concurrent hash map](../custom-implementations/src/CustomConcurrentHashMap.java) — Each stripe locks a separate custom map. Race eight workers to insert one key, then increment it with conditional replacement. A hot key still serializes updates.
11. [Tree map](../custom-implementations/src/CustomTreeMap.java) — Insert ordered keys, delete nodes with two children and look up the greatest key at or below a target. AVL rotations keep search and updates O(log n).
12. [Thread pool](../custom-implementations/src/CustomThreadPool.java) — Fill a fixed worker pool and its bounded backlog. New work is rejected when full. Exceptions surface through futures. Shutdown drains accepted tasks. Closing waits for them, so tasks must terminate.
13. [PostgreSQL connection pool](../custom-implementations/src/CustomConnectionPool.java) — Borrow the only slot, time out a second borrower and return the first lease. Verify rollback, session cleanup, reuse and replacement of a closed connection.
14. [Rate limiter](../custom-implementations/src/CustomRateLimiter.java) — A process-local token bucket permits an initial burst and refills using monotonic time. Step across a refill boundary without sleeping.
15. [Blocking queue](../custom-implementations/src/CustomBlockingQueue.java) — Track a circular buffer through 10,000 transfers. Closing wakes blocked callers. A closed queue drains existing entries before take returns null.

The base collections reject nulls. Use external synchronization for shared access to exercises 1, 2, 4–9 and 11. Keep map key equality and hash codes stable after insertion.

## Testing and debugging

[RegressionChecks](../custom-implementations/src/RegressionChecks.java) compares exercises 1–9 with JDK collections. [AdvancedChecks](../custom-implementations/src/AdvancedChecks.java) covers 10–15, including an AVL invariant check after every randomized operation. For example, run the database pool alone with `bash custom-implementations/run.sh 13`.

The launcher starts the existing Week 02 database only when stopped and stops it on exit if it started it. No application tables are created. The test uses the existing application role and an ignored local password file. For IntelliJ, use custom-implementations as the working directory, add PostgreSQL JDBC 42.7.10 to the classpath and start the database with `bash week-02/scripts/db-up.sh` from the repository root.

The pool is a learning implementation for PostgreSQL. Borrow with try-with-resources and close statements before returning the lease. Never retain the raw connection beyond its lease. The timeout bounds time waiting for a slot. Driver timeouts govern network calls. Reset uses PostgreSQL DISCARD ALL with server-side prepared statement caching disabled. This example does not track arbitrary JDBC client settings or reclaim leaked leases.

## Try the cache

Launch the [interactive shell](../custom-implementations/src/CacheShell.java) with room for two entries.

```bash
bash custom-implementations/run.sh cache 2
```

Enter one command per line. Keys and values are single tokens.

```text
SET A 1
SET B 2
GET A
SET C 3
GET B
SET visits 40 PX 30000
INCR visits
PTTL visits
SIZE
DEL visits
QUIT
```

**Predicted behavior** — Reading A makes B the least recently used entry. Inserting C evicts B, so GET B returns (nil). INCR visits returns 41 if entered before expiration and retains the original deadline. PTTL reports milliseconds remaining, -1 for no deadline or -2 for an absent key. SET without PX clears an earlier deadline.

**Design trade-offs** — The map stores node handles. A hit promotes its node in expected O(1). An insert at capacity scans up to O(n) entries to reclaim expired items before evicting a live one. SIZE also scans. One lock protects the map and list together, so a slow scan can delay concurrent readers. Consider how a second heap ordered by deadline could reduce scanning, and how to invalidate stale deadlines after SET.

This is an in-process learning implementation with a small Redis-style command set. It keeps data in memory until exit. It has no Redis network protocol, persistence, replication or distributed failover.
