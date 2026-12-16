import java.util.Objects;

/** Bounded ring buffer. Closing wakes waiters and allows remaining items to drain. */
public final class CustomBlockingQueue<T> implements AutoCloseable {
    private final Object[] buffer;
    private int head, tail, count;
    private boolean closed;

    public CustomBlockingQueue(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("Positive capacity required");
        buffer = new Object[capacity];
    }

    public synchronized int size() { return count; }

    public synchronized boolean offer(T item) {
        Objects.requireNonNull(item);
        if (closed || count == buffer.length) return false;
        buffer[tail] = item;
        tail = (tail + 1) % buffer.length;
        count++;
        notifyAll();
        return true;
    }

    public synchronized void put(T item) throws InterruptedException {
        Objects.requireNonNull(item);
        while (!closed && count == buffer.length) wait();
        if (!offer(item)) throw new IllegalStateException("Queue closed");
    }

    @SuppressWarnings("unchecked")
    public synchronized T take() throws InterruptedException {
        while (!closed && count == 0) wait();
        if (count == 0) return null;
        T item = (T) buffer[head];
        buffer[head] = null;
        head = (head + 1) % buffer.length;
        count--;
        notifyAll();
        return item;
    }

    public synchronized void close() {
        closed = true;
        notifyAll();
    }
}
