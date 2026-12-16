import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/** Each stripe owns a separate hash table, including its resize operations. */
public final class CustomConcurrentHashMap<K,V> {
    private final CustomArrayList<CustomHashMap<K,V>> stripes = new CustomArrayList<>();
    private final AtomicInteger count = new AtomicInteger();

    public CustomConcurrentHashMap() { this(16); }

    public CustomConcurrentHashMap(int partitions) {
        if (partitions < 1) throw new IllegalArgumentException("Positive stripe count required");
        for (int i = 0; i < partitions; i++) stripes.add(new CustomHashMap<>());
    }

    private CustomHashMap<K,V> stripe(K key) {
        int h = Objects.requireNonNull(key).hashCode();
        return stripes.get(Math.floorMod(h ^ (h >>> 16), stripes.size()));
    }

    public int size() { return count.get(); }

    public V get(K key) {
        var map = stripe(key);
        synchronized (map) { return map.get(key); }
    }

    public V put(K key, V value) { return insert(key, value, false); }
    public V putIfAbsent(K key, V value) { return insert(key, value, true); }

    private V insert(K key, V value, boolean onlyAbsent) {
        Objects.requireNonNull(value);
        var map = stripe(key);
        synchronized (map) {
            V old = map.get(key);
            if (old == null || !onlyAbsent) map.put(key, value);
            if (old == null) count.incrementAndGet();
            return old;
        }
    }

    public boolean replace(K key, V expected, V update) {
        Objects.requireNonNull(expected);
        Objects.requireNonNull(update);
        var map = stripe(key);
        synchronized (map) {
            if (!expected.equals(map.get(key))) return false;
            map.put(key, update);
            return true;
        }
    }

    public V remove(K key) {
        var map = stripe(key);
        synchronized (map) {
            V old = map.remove(key);
            if (old != null) count.decrementAndGet();
            return old;
        }
    }
}
