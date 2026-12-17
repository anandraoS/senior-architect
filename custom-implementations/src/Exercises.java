import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public final class Exercises {
    private record Collision(int id) {
        @Override public int hashCode() { return Integer.MIN_VALUE; }
    }

    private static void check(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (type.isInstance(ex)) return;
            throw ex;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void map() {
        var map = new CustomHashMap<Collision,Integer>();
        for (int i = 0; i < 100; i++) map.put(new Collision(i), i);
        check(42, map.put(new Collision(42), 999));
        check(100, map.size());
        for (int i = 0; i < 100; i += 2)
            check(i == 42 ? 999 : i, map.remove(new Collision(i)));
        for (int i = 1; i < 100; i += 2) check(i, map.get(new Collision(i)));
        check(null, map.get(new Collision(42)));
        check(50, map.size());
        System.out.println("100 colliding keys → update 42 → remove even keys → 50 remain");
    }

    private static void list() {
        var list = new CustomLinkedList<String>();
        list.addFirst("B");
        list.addLast("C");
        var a = list.prepend("A");
        check("B", list.get(1));
        check("C", list.removeLast());
        check("A", list.unlink(a));
        expect(IllegalArgumentException.class, () -> list.unlink(a));
        check("B", list.removeFirst());
        expect(NoSuchElementException.class, list::removeLast);
        list.addLast("D");
        check("D", list.removeFirst());
        System.out.println("A ↔ B ↔ C → drain from both ends → reuse empty list");
    }

    private static void cache() throws Exception {
        var time = new AtomicLong();
        var c = new CustomCache(2, time::get);
        c.set("A", "1");
        c.set("B", "2");
        check("1", c.get("A"));
        c.set("C", "3");
        check(null, c.get("B"));
        c.set("C", "5", 100);
        time.set(50_000_000L);
        check(6L, c.increment("C"));
        check(50L, c.pttl("C"));
        time.set(100_000_000L);
        c.set("D", "4");
        check("1", c.get("A"));
        check(-2L, c.pttl("C"));
        check(true, c.delete("D"));
        check(false, c.delete("D"));
        c.set("A", "x", 1);
        c.set("A", "plain");
        check(-1L, c.pttl("A"));
        expect(NumberFormatException.class, () -> c.increment("A"));
        c.set("A", Long.toString(Long.MAX_VALUE));
        expect(ArithmeticException.class, () -> c.increment("A"));
        check(Long.toString(Long.MAX_VALUE), c.get("A"));
        check("OK", CacheShell.execute(c, "set visits 0 px 1000"));
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++)
            threads[i] = Thread.startVirtualThread(() -> {
                for (int j = 0; j < 1000; j++) c.increment("visits");
            });
        for (var thread : threads) thread.join();
        check("4000", CacheShell.execute(c, "GET visits"));
        System.out.println("B evicted by LRU → C expired before A → 4,000 atomic increments");
    }

    private static void exercise(int id) throws Exception {
        switch (id) {
            case 1 -> map();
            case 2 -> list();
            case 3 -> cache();
            case 4 -> {
                var a = new CustomArrayList<Integer>();
                for (int i = 0; i < 32; i++) a.add(i);
                check(5, a.remove(5));
                check(6, a.get(5));
                check(31, a.size());
                expect(IndexOutOfBoundsException.class, () -> a.get(31));
                System.out.println("After growth and deletion, index 5 holds " + a.get(5));
            }
            case 5 -> {
                var set = new CustomHashSet<String>();
                check(true, set.add("order-7"));
                check(false, set.add("order-7"));
                check(1, set.size());
                check(true, set.remove("order-7"));
                System.out.println("Duplicate order rejected");
            }
            case 6 -> {
                var stack = new CustomStack<String>();
                stack.push("edit"); stack.push("save");
                check("save", stack.pop()); check("edit", stack.pop());
                expect(NoSuchElementException.class, stack::pop);
                System.out.println("Undo save before edit");
            }
            case 7 -> {
                var queue = new CustomQueue<String>();
                queue.enqueue("first"); queue.enqueue("second");
                check("first", queue.dequeue()); check("second", queue.dequeue());
                expect(NoSuchElementException.class, queue::dequeue);
                System.out.println("Processed in arrival order");
            }
            case 8 -> {
                var heap = new CustomMinHeap<Integer>();
                for (int n : new int[]{8, 1, 3, -2, 1, 4}) heap.add(n);
                for (int n : new int[]{-2, 1, 1, 3, 4, 8}) check(n, heap.poll());
                expect(NoSuchElementException.class, heap::poll);
                System.out.println("Priority order preserves duplicates");
            }
            case 9 -> {
                var trie = new CustomTrie();
                trie.add("cart"); trie.add("card");
                check(true, trie.startsWith("car"));
                check(false, trie.contains("car"));
                trie.add("car");
                check(true, trie.contains("car"));
                check(false, trie.startsWith("cat"));
                System.out.println("Shared prefix car becomes a complete word");
            }
            case 10, 11, 12, 13, 14, 15 -> AdvancedChecks.run(id);
            default -> SystemsChecks.run(id);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("test")) {
            for (int i = 1; i <= 21; i++) exercise(i);
            RegressionChecks.run();
            System.out.println("All 21 exercises passed");
        } else exercise(Integer.parseInt(args[0]));
    }
}
