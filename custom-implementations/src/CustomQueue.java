public final class CustomQueue<T> {
    private final CustomLinkedList<T> elements = new CustomLinkedList<>();
    public void enqueue(T value) { elements.addLast(value); }
    public T dequeue() { return elements.removeFirst(); }
    public int size() { return elements.size(); }
}
