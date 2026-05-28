package com.example.harness;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

public class AwaitAssertions {
    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final Duration POLL_INTERVAL = Duration.ofMillis(500);

    public static void consumed(String topic, String id) {
        KafkaSupport kafkaSupport = KafkaSupport.instance();
        kafkaSupport.start();
        try (Consumer<String, String> consumer = kafkaSupport.createConsumer("assertion-consumer-" + UUID.randomUUID())) {
            consumer.subscribe(Collections.singleton(topic));
            long end = System.currentTimeMillis() + TIMEOUT.toMillis();
            while (System.currentTimeMillis() < end) {
                ConsumerRecords<String, String> records = consumer.poll(POLL_INTERVAL);
                if (records.records(topic).stream().anyMatch(record -> id.equals(record.key()))) {
                    System.out.printf("[harness] consumed event on topic=%s id=%s%n", topic, id);
                    return;
                }
            }
        }
        throw new RuntimeException("Timed out waiting for event " + topic + " with id=" + id);
    }

    public static void persisted(String table, String id) {
        PersistenceHarness persistence = PersistenceHarness.instance();
        if (!persistence.awaitRecord(table, id, TIMEOUT)) {
            throw new RuntimeException("Timed out waiting for persisted record " + table + " id=" + id);
        }
        System.out.printf("[harness] persisted record found table=%s id=%s%n", table, id);
    }
}
