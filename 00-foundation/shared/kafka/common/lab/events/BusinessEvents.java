package lab.events;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.core.env.Environment;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.MeterRegistry;

/** Best-effort lab telemetry. No Kafka network operations run on request threads. */
public final class BusinessEvents implements DisposableBean {
    private static final Logger LOG = LoggerFactory.getLogger(BusinessEvents.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final AtomicBoolean running = new AtomicBoolean();
    private final String topic, source, group, broker;
    private final MeterRegistry metrics;
    private final ThreadPoolExecutor sender;
    private KafkaProducer<String,String> producer;
    private Thread reader;

    public BusinessEvents(Environment env, MeterRegistry metrics) {
        this.metrics = metrics;
        topic = env.getRequiredProperty("lab.kafka.topic");
        source = env.getRequiredProperty("lab.kafka.source");
        broker = env.getProperty("lab.kafka.bootstrap-servers", "localhost:9092");
        group = env.getRequiredProperty("lab.kafka.group");
        sender = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(2048),
                Thread.ofPlatform().daemon().name("weekly-sender").factory());
        if (!env.getProperty("lab.kafka.enabled", Boolean.class, false)) return;
        running.set(true);
        reader = Thread.ofPlatform().daemon().name("weekly-consumer").start(this::consume);
        LOG.info("Weekly Kafka enabled source={} topic={} group={}", source, topic, group);
    }

    public boolean enabled() { return running.get(); }

    public void publish(String type, String keyField, Object response, String... fields) {
        if (!enabled()) return;
        try {
            JsonNode data = response instanceof String s ? json.readTree(s) : json.valueToTree(response);
            if (data.path("replayed").asBoolean(false)) return;
            if (type.equals("PaymentCompleted") && !"SUCCEEDED".equals(data.path("status").asString())) return;
            if (type.equals("OrderCreated") && !"CONFIRMED".equals(data.path("status").asString())) return;
            String id = UUID.randomUUID().toString();
            String key = keyField == null ? id : data.required(keyField).asString();
            var event = json.createObjectNode().put("id", id).put("eventType", type)
                    .put("source", source).put("occurredAt", Instant.now().toString());
            for (String field : fields) if (data.has(field)) event.set(field, data.get(field));
            String payload = json.writeValueAsString(event);
            sender.execute(() -> send(key, payload));
        } catch (RuntimeException ex) {
            failed(ex);
        }
    }

    private void failed(Exception ex) {
        double count = metrics.counter("weekly.kafka.failed", "topic", topic).count();
        metrics.counter("weekly.kafka.failed", "topic", topic).increment();
        if (count % 1000 == 0) LOG.warn("Kafka publication failed topic={} cause={}", topic, ex.getClass().getSimpleName());
    }

    private void send(String key, String value) {
        try {
            if (producer == null) {
                producer = new KafkaProducer<>(Map.of("bootstrap.servers", broker, "acks", "all",
                        "enable.idempotence", true, "max.block.ms", 1500, "linger.ms", 10,
                        "buffer.memory", 4194304L, "request.timeout.ms", 5000, "delivery.timeout.ms", 15000),
                        new StringSerializer(), new StringSerializer());
            }
            producer.send(new ProducerRecord<>(topic, key, value), (metadata, error) -> {
                if (error != null) failed(error);
                else metrics.counter("weekly.kafka.sent", "topic", topic).increment();
            });
        } catch (RuntimeException ex) { failed(ex); }
    }

    private void consume() {
        while (running.get()) {
            try (var consumer = new KafkaConsumer<String,String>(Map.of("bootstrap.servers", broker,
                    "group.id", group, "enable.auto.commit", false, "auto.offset.reset", "earliest",
                    "default.api.timeout.ms", 3000, "session.timeout.ms", 10000, "heartbeat.interval.ms", 3000),
                    new StringDeserializer(), new StringDeserializer())) {
                consumer.subscribe(List.of(topic));
                while (running.get()) {
                    var batch = consumer.poll(Duration.ofMillis(250));
                    if (batch.isEmpty()) continue;
                    for (var record : batch) {
                        String type = classify(record.value());
                        var counter = metrics.counter("weekly.kafka.consumed", "topic", topic, "event", type);
                        counter.increment();
                        if (counter.count() == 1) LOG.info("Consumed topic={} event={} partition={} offset={}",
                                topic, type, record.partition(), record.offset());
                    }
                    consumer.commitSync();
                }
            } catch (RuntimeException ex) {
                if (!running.get()) return;
                LOG.warn("Kafka consumer retry topic={} cause={}", topic, ex.getClass().getSimpleName());
                try { Thread.sleep(1500); } catch (InterruptedException stop) { return; }
            }
        }
    }

    private String classify(String value) {
        try {
            String type = json.readTree(value).path("eventType").asString("");
            return switch (type) {
                case "BookSearched", "OrderCreated", "MoneyTransferred", "ParcelTracked", "PaymentCompleted",
                     "TransferPosted", "OrderConfirmed", "PointsEarned", "PointsRedeemed" -> type;
                default -> "Other";
            };
        } catch (RuntimeException ex) { return "Invalid"; }
    }

    @Override public void destroy() throws InterruptedException {
        running.set(false);
        sender.shutdown();
        if (!sender.awaitTermination(2, TimeUnit.SECONDS)) sender.shutdownNow();
        if (producer != null) producer.close(Duration.ofSeconds(2));
        if (reader != null) reader.join(1000);
    }
}
