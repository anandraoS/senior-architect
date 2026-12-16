import java.util.NoSuchElementException;
import java.util.Objects;

/** Doubly linked deque with stable node handles for the cache. */
public final class CustomLinkedList<T> {
    static final class Node<T> {
        final T value;
        private CustomLinkedList<T> owner;
        private Node<T> prev, next;
        private Node(T value, CustomLinkedList<T> owner) {
            this.value = Objects.requireNonNull(value);
            this.owner = owner;
        }
        Node<T> next() { return next; }
    }
    private Node<T> first, last;
    private int size;
    public int size() { return size; }
    Node<T> head() { return first; }

    Node<T> prepend(T value) {
        var node = new Node<>(value, this);
        linkFirst(node);
        return node;
    }

    private void linkFirst(Node<T> node) {
        node.next = first;
        if (first == null) last = node;
        else first.prev = node;
        first = node;
        size++;
    }

    public void addFirst(T value) { prepend(value); }
    public void addLast(T value) {
        var node = new Node<>(value, this);
        node.prev = last;
        if (last == null) first = node;
        else last.next = node;
        last = node;
        size++;
    }

    private void detach(Node<T> node) {
        if (node.owner != this) throw new IllegalArgumentException("Foreign or removed node");
        if (node.prev == null) first = node.next;
        else node.prev.next = node.next;
        if (node.next == null) last = node.prev;
        else node.next.prev = node.prev;
        node.next = node.prev = null;
        size--;
    }

    void promote(Node<T> node) {
        if (node == first) return;
        detach(node);
        linkFirst(node);
    }

    T unlink(Node<T> node) {
        if (node == null) throw new NoSuchElementException();
        detach(node);
        node.owner = null;
        return node.value;
    }

    public T removeFirst() { return unlink(first); }
    public T removeLast() { return unlink(last); }
    public T get(int index) {
        Objects.checkIndex(index, size);
        if (index < size / 2) {
            var p = first;
            for (int i = 0; i < index; i++) p = p.next;
            return p.value;
        }
        var p = last;
        for (int i = size - 1; i > index; i--) p = p.prev;
        return p.value;
    }
}
