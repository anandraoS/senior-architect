import java.util.Objects;
import java.util.function.LongSupplier;

/** Single-process string cache. Operations are atomic under one monitor. */
public final class CustomCache {
    private static final class Item {
        final String key;
        String value;
        long start, lifetime;
        Item(String key, String value) { this.key = key; this.value = value; }
        boolean expired(long now) { return lifetime != 0 && now - start >= lifetime; }
    }

    private final CustomHashMap<String,CustomLinkedList.Node<Item>> index = new CustomHashMap<>();
    private final CustomLinkedList<Item> recent = new CustomLinkedList<>();
    private final int capacity;
    private final LongSupplier clock;

    public CustomCache(int capacity) { this(capacity, System::nanoTime); }
    CustomCache(int capacity, LongSupplier clock) {
        if (capacity < 1) throw new IllegalArgumentException("Capacity must be positive");
        this.capacity = capacity;
        this.clock = Objects.requireNonNull(clock);
    }

    private void drop(CustomLinkedList.Node<Item> node) {
        index.remove(recent.unlink(node).key);
    }

    private CustomLinkedList.Node<Item> lookup(String key, long now) {
        var node = index.get(key);
        if (node != null && node.value.expired(now)) {
            drop(node);
            return null;
        }
        return node;
    }

    private void purge(long now) {
        for (var node = recent.head(); node != null;) {
            var next = node.next();
            if (node.value.expired(now)) drop(node);
            node = next;
        }
    }

    public synchronized int size() {
        purge(clock.getAsLong());
        return index.size();
    }

    public synchronized String get(String key) {
        var node = lookup(key, clock.getAsLong());
        if (node == null) return null;
        recent.promote(node);
        return node.value.value;
    }

    public synchronized void set(String key, String value) { store(key, value, 0); }
    public synchronized void set(String key, String value, long ttlMillis) {
        if (ttlMillis <= 0) throw new IllegalArgumentException("TTL must be positive");
        store(key, value, Math.multiplyExact(ttlMillis, 1_000_000L));
    }

    private void store(String key, String value, long nanos) {
        Objects.requireNonNull(value);
        long now = clock.getAsLong();
        var node = lookup(key, now);
        if (node == null) {
            if (index.size() == capacity) purge(now);
            if (index.size() == capacity) index.remove(recent.removeLast().key);
            node = recent.prepend(new Item(key, value));
            index.put(key, node);
        } else {
            recent.promote(node);
            node.value.value = value;
        }
        node.value.start = now;
        node.value.lifetime = nanos;
    }

    public synchronized boolean delete(String key) {
        var node = lookup(key, clock.getAsLong());
        if (node == null) return false;
        drop(node);
        return true;
    }

    /** Remaining milliseconds. -2 means missing, -1 means no expiration. */
    public synchronized long pttl(String key) {
        long now = clock.getAsLong();
        var node = lookup(key, now);
        if (node == null) return -2;
        var item = node.value;
        return item.lifetime == 0 ? -1 : (item.lifetime - (now - item.start)) / 1_000_000L;
    }

    public synchronized long increment(String key) {
        var node = lookup(key, clock.getAsLong());
        if (node == null) {
            store(key, "1", 0);
            return 1;
        }
        long value = Math.incrementExact(Long.parseLong(node.value.value));
        node.value.value = Long.toString(value);
        recent.promote(node);
        return value;
    }
}
