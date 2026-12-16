import java.util.Objects;

public final class CustomArrayList<T> {
    private Object[] data = new Object[4];
    private int size;
    public int size() { return size; }

    public void add(T value) {
        Objects.requireNonNull(value);
        if (size == data.length) {
            Object[] grown = new Object[Math.multiplyExact(size, 2)];
            System.arraycopy(data, 0, grown, 0, size);
            data = grown;
        }
        data[size++] = value;
    }

    @SuppressWarnings("unchecked")
    public T get(int i) { return (T) data[Objects.checkIndex(i, size)]; }

    public void set(int i, T value) {
        data[Objects.checkIndex(i, size)] = Objects.requireNonNull(value);
    }

    public T remove(int i) {
        T value = get(i);
        System.arraycopy(data, i + 1, data, i, size - i - 1);
        data[--size] = null;
        return value;
    }
}
