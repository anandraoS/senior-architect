import java.util.NoSuchElementException;

public final class CustomMinHeap<T extends Comparable<? super T>> {
    private final CustomArrayList<T> data = new CustomArrayList<>();
    public int size() { return data.size(); }

    public void add(T value) {
        data.add(value);
        int i = size() - 1;
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (data.get(parent).compareTo(value) <= 0) break;
            data.set(i, data.get(parent));
            i = parent;
        }
        data.set(i, value);
    }

    public T peek() {
        if (size() == 0) throw new NoSuchElementException();
        return data.get(0);
    }

    public T poll() {
        T min = peek();
        T replacement = data.remove(size() - 1);
        if (size() == 0) return min;
        int i = 0;
        while (i < size() / 2) {
            int child = i * 2 + 1;
            if (child + 1 < size() && data.get(child + 1).compareTo(data.get(child)) < 0)
                child++;
            if (replacement.compareTo(data.get(child)) <= 0) break;
            data.set(i, data.get(child));
            i = child;
        }
        data.set(i, replacement);
        return min;
    }
}
