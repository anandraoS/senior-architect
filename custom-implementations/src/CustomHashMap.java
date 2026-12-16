import java.util.Objects;

/** Separate chaining. Missing keys return null. Keys and values must be non-null. */
public final class CustomHashMap<K,V> {
    private static final class Entry<K,V> {
        final K key;
        final int hash;
        V value;
        Entry<K,V> next;
        Entry(K key, V value, int hash, Entry<K,V> next) {
            this.key = key;
            this.value = value;
            this.hash = hash;
            this.next = next;
        }
    }

    @SuppressWarnings("unchecked")
    private Entry<K,V>[] buckets(int n) {
        return (Entry<K,V>[]) new Entry<?,?>[n];
    }

    private Entry<K,V>[] table = buckets(8);
    private int size;

    public int size() { return size; }

    private int hash(K key) {
        int h = Objects.requireNonNull(key).hashCode();
        return h ^ (h >>> 16);
    }

    private int slot(int hash) { return hash & (table.length - 1); }

    private Entry<K,V> find(K key, int hash) {
        for (var e = table[slot(hash)]; e != null; e = e.next)
            if (hash == e.hash && key.equals(e.key)) return e;
        return null;
    }

    public V get(K key) {
        var entry = find(key, hash(key));
        return entry == null ? null : entry.value;
    }

    public boolean containsKey(K key) { return get(key) != null; }

    public V put(K key, V value) {
        Objects.requireNonNull(value);
        int h = hash(key);
        var existing = find(key, h);
        if (existing != null) {
            V old = existing.value;
            existing.value = value;
            return old;
        }
        if (size >= table.length - table.length / 4) grow();
        int index = slot(h);
        table[index] = new Entry<>(key, value, h, table[index]);
        size++;
        return null;
    }

    private void grow() {
        var old = table;
        table = buckets(Math.multiplyExact(old.length, 2));
        for (var head : old) {
            while (head != null) {
                var next = head.next;
                int index = slot(head.hash);
                head.next = table[index];
                table[index] = head;
                head = next;
            }
        }
    }

    public V remove(K key) {
        int h = hash(key);
        int index = slot(h);
        Entry<K,V> previous = null;
        for (var e = table[index]; e != null; e = e.next) {
            if (e.hash == h && key.equals(e.key)) {
                if (previous == null) table[index] = e.next;
                else previous.next = e.next;
                size--;
                return e.value;
            }
            previous = e;
        }
        return null;
    }
}
