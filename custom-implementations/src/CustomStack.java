public final class CustomStack<T> {
    private final CustomLinkedList<T> elements = new CustomLinkedList<>();
    public void push(T value) { elements.addFirst(value); }
    public T pop() { return elements.removeFirst(); }
    public int size() { return elements.size(); }
}
