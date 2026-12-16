public final class CustomHashSet<T> {
    private final CustomHashMap<T,Boolean> entries = new CustomHashMap<>();
    public boolean add(T value) { return entries.put(value, true) == null; }
    public boolean contains(T value) { return entries.containsKey(value); }
    public boolean remove(T value) { return entries.remove(value) != null; }
    public int size() { return entries.size(); }
}
