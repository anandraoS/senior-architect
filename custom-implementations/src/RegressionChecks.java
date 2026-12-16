import java.util.*;

/** Seeded comparisons use JDK collections only as test oracles. */
final class RegressionChecks {
    private static void same(Object expected, Object actual, int step) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("Step " + step + ": expected " + expected + ", got " + actual);
    }

    static void run() {
        var random = new Random(20261217);
        var map = new CustomHashMap<Integer,Integer>();
        var expectedMap = new HashMap<Integer,Integer>();
        var heap = new CustomMinHeap<Integer>();
        var expectedHeap = new PriorityQueue<Integer>();
        var list = new CustomLinkedList<Integer>();
        var expectedList = new LinkedList<Integer>();
        var array = new CustomArrayList<Integer>();
        var expectedArray = new ArrayList<Integer>();
        var set = new CustomHashSet<Integer>();
        var expectedSet = new HashSet<Integer>();
        var queue = new CustomQueue<Integer>();
        var stack = new CustomStack<Integer>();
        var expectedQueue = new ArrayDeque<Integer>();
        var expectedStack = new ArrayDeque<Integer>();
        var trie = new CustomTrie();
        var words = new HashSet<String>();
        var cache = new CustomCache(8);
        var lru = new LinkedHashMap<Integer,String>(16, .75f, true);
        for (int i = 0; i < 10000; i++) {
            int k = random.nextInt(257) - 128;
            String key = Integer.toString(k);
            if (random.nextBoolean()) {
                same(expectedMap.put(k, i), map.put(k, i), i);
                same(expectedSet.add(k), set.add(k), i);
                words.add(key);
                trie.add(key);
            } else {
                same(expectedMap.remove(k), map.remove(k), i);
                same(expectedSet.remove(k), set.remove(k), i);
            }
            same(expectedMap.get(-k), map.get(-k), i);
            same(expectedMap.size(), map.size(), i);
            same(expectedSet.contains(-k), set.contains(-k), i);
            same(words.contains(key), trie.contains(key), i);
            if (expectedHeap.isEmpty() || random.nextBoolean()) {
                expectedHeap.add(k); heap.add(k);
                expectedStack.push(k); stack.push(k);
                expectedQueue.add(k); queue.enqueue(k);
                expectedArray.add(k); array.add(k);
                if (random.nextBoolean()) {
                    expectedList.addFirst(k); list.addFirst(k);
                } else {
                    expectedList.addLast(k); list.addLast(k);
                }
            } else {
                same(expectedHeap.remove(), heap.poll(), i);
                same(expectedStack.pop(), stack.pop(), i);
                same(expectedQueue.remove(), queue.dequeue(), i);
                int pos = random.nextInt(expectedArray.size());
                same(expectedArray.remove(pos), array.remove(pos), i);
                same(expectedList.get(pos), list.get(pos), i);
                if (random.nextBoolean()) same(expectedList.removeFirst(), list.removeFirst(), i);
                else same(expectedList.removeLast(), list.removeLast(), i);
            }
            int slot = Math.floorMod(k, 16);
            String id = Integer.toString(slot);
            if (random.nextBoolean()) {
                lru.put(slot, key);
                if (lru.size() > 8) lru.pollFirstEntry();
                cache.set(id, key);
            } else same(lru.get(slot), cache.get(id), i);
            same(lru.size(), cache.size(), i);
        }
        System.out.println("10,000 seeded comparison steps passed across all nine implementations");
    }
}
