# Build Java collections from scratch

Start with the [hash map](../custom-implementations/src/CustomHashMap.java) and [linked list](../custom-implementations/src/CustomLinkedList.java). The [cache](../custom-implementations/src/CustomCache.java) combines them. Follow a cache hit in IntelliJ to see how a key lookup moves an existing node to the front without searching the list.

Use JDK 21 and Bash from the repository root. The examples need no database, broker, external dependencies or Docker services.

```bash
bash custom-implementations/run.sh 1
bash custom-implementations/run.sh 2
bash custom-implementations/run.sh 3
bash custom-implementations/run.sh test
```

A number selects a single exercise. The test command runs all nine with explicit assertions. Compiled classes stay under the ignored .run directory. In IntelliJ mark custom-implementations/src as Sources Root and run [Exercises](../custom-implementations/src/Exercises.java) with a number as its program argument.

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

The storage uses arrays and custom nodes. The collections reject nulls and require external synchronization when shared. The cache synchronizes its public operations. Keep map key equality and hash codes stable after insertion.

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
