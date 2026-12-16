import java.util.Objects;

/** Sorted map using AVL rotations. Null keys and values are excluded. */
public final class CustomTreeMap<K extends Comparable<? super K>,V> {
    private final class Node {
        K key;
        V value;
        Node left, right;
        int height = 1;
        Node(K key, V value) { this.key = key; this.value = value; }
    }
    private Node root;
    private int size;
    public int size() { return size; }
    private int height(Node n) { return n == null ? 0 : n.height; }
    private void refresh(Node n) { n.height = 1 + Math.max(height(n.left), height(n.right)); }

    private Node right(Node n) {
        Node top = n.left;
        n.left = top.right;
        top.right = n;
        refresh(n);
        refresh(top);
        return top;
    }

    private Node left(Node n) {
        Node top = n.right;
        n.right = top.left;
        top.left = n;
        refresh(n);
        refresh(top);
        return top;
    }

    private Node balance(Node n) {
        refresh(n);
        int delta = height(n.left) - height(n.right);
        if (delta > 1) {
            if (height(n.left.right) > height(n.left.left)) n.left = left(n.left);
            return right(n);
        }
        if (delta < -1) {
            if (height(n.right.left) > height(n.right.right)) n.right = right(n.right);
            return left(n);
        }
        return n;
    }

    public V get(K key) {
        Objects.requireNonNull(key);
        Node n = root;
        while (n != null) {
            int cmp = key.compareTo(n.key);
            if (cmp == 0) return n.value;
            n = cmp < 0 ? n.left : n.right;
        }
        return null;
    }

    public K floorKey(K key) {
        Objects.requireNonNull(key);
        Node n = root;
        K candidate = null;
        while (n != null) {
            int cmp = key.compareTo(n.key);
            if (cmp == 0) return n.key;
            if (cmp < 0) n = n.left;
            else { candidate = n.key; n = n.right; }
        }
        return candidate;
    }

    public V put(K key, V value) {
        Objects.requireNonNull(value);
        V old = get(key);
        root = insert(root, key, value);
        if (old == null) size++;
        return old;
    }

    private Node insert(Node n, K key, V value) {
        if (n == null) return new Node(key, value);
        int cmp = key.compareTo(n.key);
        if (cmp < 0) n.left = insert(n.left, key, value);
        else if (cmp > 0) n.right = insert(n.right, key, value);
        else n.value = value;
        return balance(n);
    }

    public V remove(K key) {
        V old = get(key);
        if (old != null) {
            root = delete(root, key);
            size--;
        }
        return old;
    }

    private Node delete(Node n, K key) {
        int cmp = key.compareTo(n.key);
        if (cmp < 0) n.left = delete(n.left, key);
        else if (cmp > 0) n.right = delete(n.right, key);
        else {
            if (n.left == null) return n.right;
            if (n.right == null) return n.left;
            Node successor = n.right;
            while (successor.left != null) successor = successor.left;
            n.key = successor.key;
            n.value = successor.value;
            n.right = delete(n.right, successor.key);
        }
        return balance(n);
    }

    void checkBalance() { verify(root); }
    private int verify(Node n) {
        if (n == null) return 0;
        int a = verify(n.left), b = verify(n.right);
        if (Math.abs(a-b) > 1 || n.height != 1 + Math.max(a,b))
            throw new AssertionError("Invalid AVL height at " + n.key);
        return n.height;
    }
}
