import java.util.Objects;

/** In-memory partitioned log with independent group cursors and explicit commits. */
public final class CustomMessageQueue {
    public record Message(String topic, int partition, int offset, String key, String value) {}
    private static final class Partition {
        final CustomArrayList<Message> log = new CustomArrayList<>();
        final CustomHashMap<String,Integer> cursors = new CustomHashMap<>();
        int offset(String group) {
            Integer next = cursors.get(group);
            return next == null ? 0 : next;
        }
    }
    private final CustomHashMap<String,Partition[]> topics = new CustomHashMap<>();

    public synchronized void createTopic(String topic, int count) {
        if (topic.isBlank() || count < 1 || topics.containsKey(topic))
            throw new IllegalArgumentException("Expected unique topic and positive partition count");
        var partitions = new Partition[count];
        for (int i = 0; i < count; i++) partitions[i] = new Partition();
        topics.put(topic, partitions);
    }

    private Partition[] partitions(String topic) {
        var result = topics.get(topic);
        if (result == null) throw new IllegalArgumentException("Unknown topic");
        return result;
    }

    public synchronized Message publish(String topic, String key, String value) {
        var parts = partitions(topic);
        int id = Math.floorMod(key.hashCode(), parts.length);
        var log = parts[id].log;
        var message = new Message(topic, id, log.size(), key, Objects.requireNonNull(value));
        log.add(message);
        return message;
    }

    /** Repeated poll before commit returns the same message, including after a failed handler. */
    public synchronized Message poll(String group, String topic, int partition) {
        var p = partitions(topic)[partition];
        int next = p.offset(group);
        return next == p.log.size() ? null : p.log.get(next);
    }

    public synchronized boolean commit(String group, Message message) {
        Objects.requireNonNull(message);
        if (poll(group, message.topic(), message.partition()) != message) return false;
        partitions(message.topic())[message.partition()].cursors.put(group, message.offset() + 1);
        return true;
    }

    public synchronized void seek(String group, String topic, int partition, int offset) {
        var p = partitions(topic)[partition];
        if (offset < 0 || offset > p.log.size()) throw new IllegalArgumentException("Invalid offset");
        p.cursors.put(group, offset);
    }

    public synchronized long lag(String group, String topic) {
        long remaining = 0;
        for (var p : partitions(topic)) remaining += p.log.size() - p.offset(group);
        return remaining;
    }
}
