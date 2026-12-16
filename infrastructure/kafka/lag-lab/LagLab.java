import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.RebalanceInProgressException;
import org.apache.kafka.common.serialization.*;

public final class LagLab {
    static final String BROKER = "kafka:29092";
    static final String TOPIC = "lag-lab-" + Instant.now().getEpochSecond();
    static final String GROUP = TOPIC + "-workers";
    static final int TOTAL = 100_000;
    static final AtomicBoolean running = new AtomicBoolean(true);
    static final AtomicReference<Throwable> failure = new AtomicReference<>();
    static final BitSet seen = new BitSet(TOTAL);
    static final List<Thread> workers = new ArrayList<>();
    static volatile String metrics = "";
    static int sent, peak;
    static long start = System.currentTimeMillis();

    static void check() {
        if (failure.get() != null) throw new IllegalStateException("Worker failed", failure.get());
        if (System.currentTimeMillis() - start > 300_000) throw new IllegalStateException("Lab timed out");
    }

    static void addWorker() {
        workers.add(Thread.ofPlatform().name("worker-" + workers.size()).start(() -> {
            var config = Map.<String,Object>of("bootstrap.servers", BROKER, "group.id", GROUP,
                    "enable.auto.commit", false, "auto.offset.reset", "earliest",
                    "max.poll.records", 100, "metadata.max.age.ms", 1000,
                    "partition.assignment.strategy", RangeAssignor.class.getName());
            try (var c = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
                c.subscribe(List.of(TOPIC));
                while (running.get()) {
                    var batch = c.poll(Duration.ofMillis(200));
                    if (batch.isEmpty()) continue;
                    Thread.sleep(2L * batch.count()); // 2 ms of work per record, identical in every phase
                    synchronized (seen) {
                        for (var r : batch) {
                            int id = Integer.parseInt(r.key());
                            if (id < 0 || id >= TOTAL || !r.value().equals("{\"orderId\":" + id + "}"))
                                throw new IllegalStateException("Invalid record at " + r.offset());
                            seen.set(id); // idempotent if a rebalance redelivers an uncommitted batch
                        }
                    }
                    try { c.commitSync(); }
                    catch (CommitFailedException | RebalanceInProgressException e) {
                        // Rejoin and resume at the last successfully committed position.
                        c.unsubscribe();
                        c.subscribe(List.of(TOPIC));
                    }
                }
            } catch (Throwable ex) { failure.compareAndSet(null, ex); }
        }));
    }

    record Snapshot(int end, int committed, int members) {
        int lag() { return end - committed; }
    }

    static Snapshot sample(Admin admin, int partitions) throws Exception {
        check();
        var requests = new HashMap<TopicPartition,OffsetSpec>();
        for (int i=0; i<partitions; i++) requests.put(new TopicPartition(TOPIC,i),OffsetSpec.latest());
        var offsets = admin.listConsumerGroupOffsets(GROUP).partitionsToOffsetAndMetadata().get();
        var ends = admin.listOffsets(requests).all().get();
        var group = admin.describeConsumerGroups(List.of(GROUP)).all().get().get(GROUP);
        int members = (int) group.members().stream().filter(m -> !m.assignment().topicPartitions().isEmpty()).count();
        int end=0, committed=0;
        StringBuilder out = new StringBuilder();
        for (var tp : requests.keySet()) {
            int last = Math.toIntExact(ends.get(tp).offset());
            int done = offsets.get(tp)==null ? 0 : Math.toIntExact(offsets.get(tp).offset());
            end += last;
            committed += done;
            out.append("lag_lab_partition_lag{partition=\"").append(tp.partition()).append("\"} ").append(last-done).append('\n');
        }
        int lag=end-committed;
        peak=Math.max(peak,lag);
        metrics=out+"lag_lab_end "+end+"\nlag_lab_committed "+committed+"\nlag_lab_lag "+lag+
                "\nlag_lab_workers "+members+"\nlag_lab_partitions "+partitions+"\nlag_lab_peak "+peak+"\n";
        System.out.printf("%s partitions=%d assigned=%d produced=%d committed=%d lag=%d%n",
                Instant.now(),partitions,members,end,committed,lag);
        return new Snapshot(end,committed,members);
    }

    static void produce(KafkaProducer<String,String> p, int count, int partitions) throws Exception {
        var acknowledgements = new ArrayList<Future<RecordMetadata>>();
        for (int i=0;i<count;i++) {
            int id=sent++;
            acknowledgements.add(p.send(new ProducerRecord<>(TOPIC,id%partitions,Integer.toString(id),
                    "{\"orderId\":"+id+"}")));
        }
        for (var ack : acknowledgements) ack.get();
    }

    static void run(Admin admin) throws Exception {
        System.out.println("Topic="+TOPIC+" group="+GROUP+" startMs="+start);
        admin.createTopics(List.of(new NewTopic(TOPIC,1,(short)1)
                .configs(Map.of("retention.ms","86400000")))).all().get();
        addWorker();
        Thread.sleep(4000);
        try (var producer = new KafkaProducer<String,String>(Map.of("bootstrap.servers",BROKER,
                "acks","all","enable.idempotence",true,"metadata.max.age.ms",1000),
                new StringSerializer(),new StringSerializer())) {
            while (sample(admin,1).members()!=1) Thread.sleep(1000);
            Thread.sleep(3000);
            for (int i=0;i<10;i++) {
                produce(producer,2000,1);
                Thread.sleep(1000);
                sample(admin,1);
            }
            admin.createPartitions(Map.of(TOPIC,NewPartitions.increaseTo(6))).all().get();
            Thread.sleep(2000);
            Snapshot expanded=sample(admin,6);
            System.out.println("After expansion, prior records still on partition 0");
            for (int i=0;i<40;i++) {
                if (i==10) for (int j=1;j<6;j++) addWorker();
                produce(producer,2000,6);
                Thread.sleep(1000);
                var s=sample(admin,6);
                if(i==9) System.out.println("One worker over six partitions: deltaCommitted="+(s.committed()-expanded.committed()));
            }
            Snapshot s=sample(admin,6);
            while (s.lag()>0 || s.members()!=6) { Thread.sleep(1000); s=sample(admin,6); }
            synchronized (seen) {
                if (s.end()!=TOTAL || s.committed()!=TOTAL || seen.cardinality()!=TOTAL)
                    throw new IllegalStateException("Record verification failed");
                System.out.printf("PASS unique=%d committed=%d peak=%d lag=%d endMs=%d%n",
                        seen.cardinality(),s.committed(),peak,s.lag(),System.currentTimeMillis());
            }
            Thread.sleep(7000); // leave the final zero visible for Prometheus scrapes
        }
    }

    public static void main(String[] args) throws Exception {
        var server=HttpServer.create(new InetSocketAddress(9406),0);
        server.createContext("/metrics", x -> {
            byte[] bytes=metrics.getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().set("Content-Type","text/plain; version=0.0.4");
            x.sendResponseHeaders(200,bytes.length);
            try(var out=x.getResponseBody()){out.write(bytes);}
        });
        server.start();
        try (Admin admin=Admin.create(Map.of("bootstrap.servers",BROKER))) { run(admin); }
        finally {
            running.set(false);
            server.stop(0);
            for (var worker : workers) worker.join(5000);
        }
    }
}
