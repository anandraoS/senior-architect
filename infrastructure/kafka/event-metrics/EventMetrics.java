import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.serialization.StringDeserializer;

/** Independent read-only projection. Replay retained records on restart without touching application groups. */
public class EventMetrics {
    private static final Map<String, LongAdder> totals = new ConcurrentHashMap<>();
    private static final Set<String> types = Set.of("BookSearched", "OrderCreated", "MoneyTransferred",
            "ParcelTracked", "PaymentCompleted", "TransferPosted", "OrderConfirmed", "PointsEarned", "PointsRedeemed");

    public static void main(String[] args) throws Exception {
        var topics = Files.readAllLines(Path.of("/app/topics.txt"));
        var json = new ObjectMapper();
        var server = HttpServer.create(new InetSocketAddress(9405), 0);
        server.createContext("/metrics", exchange -> {
            StringBuilder text = new StringBuilder("# TYPE weekly_business_events_total counter\n");
            totals.forEach((labels, value) -> text.append("weekly_business_events_total{").append(labels)
                    .append("} ").append(value.sum()).append('\n'));
            byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; version=0.0.4");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try (var consumer = new KafkaConsumer<String,String>(Map.of("bootstrap.servers","kafka:29092",
                "enable.auto.commit",false,"auto.offset.reset","earliest","isolation.level","read_committed"),
                new StringDeserializer(), new StringDeserializer())) {
            var partitions = topics.stream().flatMap(t -> consumer.partitionsFor(t).stream())
                    .map(p -> new org.apache.kafka.common.TopicPartition(p.topic(), p.partition())).toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            while (true) {
                for (var record : consumer.poll(Duration.ofMillis(500))) {
                    if (record.value() == null) continue;
                    try {
                        var event = json.readTree(record.value());
                        String type = event.path("eventType").asText("");
                        if (!types.contains(type) || !event.hasNonNull("id") || !event.hasNonNull("source")) continue;
                        String labels = "topic=\"" + record.topic() + "\",event=\"" + type + "\"";
                        totals.computeIfAbsent(labels, k -> new LongAdder()).increment();
                    } catch (com.fasterxml.jackson.core.JsonProcessingException ignored) {
                        // Non-JSON records produced interactively are not application events.
                    }
                }
            }
        } finally { server.stop(0); }
    }
}
