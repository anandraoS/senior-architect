import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.NoSuchElementException;

/** Counterclockwise ownership on a sorted ring with virtual nodes. */
public final class CustomConsistentHash {
    private final CustomTreeMap<Long,String> ring = new CustomTreeMap<>();
    private final CustomHashMap<String,long[]> positions = new CustomHashMap<>();
    private final MessageDigest digest;
    private final int replicas;

    public CustomConsistentHash(int replicas) {
        if (replicas < 1) throw new IllegalArgumentException("Positive replica count required");
        this.replicas = replicas;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private long hash(String value) {
        return ByteBuffer.wrap(digest.digest(value.getBytes(StandardCharsets.UTF_8))).getLong();
    }

    public synchronized boolean add(String server) {
        if (server.isBlank()) throw new IllegalArgumentException("Empty server name");
        if (positions.containsKey(server)) return false;
        long[] points = new long[replicas];
        for (int i = 0; i < replicas; i++) {
            long point = hash(server + "#" + i);
            while (ring.get(point) != null) point++;
            points[i] = point;
            ring.put(point, server);
        }
        positions.put(server, points);
        return true;
    }

    public synchronized boolean remove(String server) {
        long[] points = positions.remove(server);
        if (points == null) return false;
        for (long point : points) ring.remove(point);
        return true;
    }

    public synchronized String owner(String key) {
        if (ring.size() == 0) throw new NoSuchElementException("Empty ring");
        Long point = ring.floorKey(hash(key));
        if (point == null) point = ring.floorKey(Long.MAX_VALUE);
        return ring.get(point);
    }
}
