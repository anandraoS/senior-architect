import java.util.Objects;

public final class CustomTrie {
    private static final class Node {
        final CustomHashMap<Character,Node> children = new CustomHashMap<>();
        boolean terminal;
    }
    private final Node root = new Node();

    private Node walk(String text, boolean create) {
        Objects.requireNonNull(text);
        Node node = root;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            Node child = node.children.get(c);
            if (child == null) {
                if (!create) return null;
                child = new Node();
                node.children.put(c, child);
            }
            node = child;
        }
        return node;
    }

    public void add(String word) { walk(word, true).terminal = true; }
    public boolean startsWith(String prefix) { return walk(prefix, false) != null; }
    public boolean contains(String word) {
        Node node = walk(word, false);
        return node != null && node.terminal;
    }
}
