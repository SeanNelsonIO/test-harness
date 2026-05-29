package com.example.harness.kafka;

import com.example.harness.TestContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/**
 * Test harness for publishing and asserting Kafka messages with testId-based correlation.
 */
public class KafkaTestHarness {

    private final String bootstrapServers;
    private final ObjectMapper mapper = new ObjectMapper();

    public KafkaTestHarness(String bootstrapServers) {
        this.bootstrapServers = bootstrapServers;
    }

    /**
     * Publish a message with testId and correlationId injected as Kafka headers.
     */
    public void publish(String topic, Object payload, TestContext ctx) throws Exception {
        String payloadStr = payload instanceof String s ? s : mapper.writeValueAsString(payload);

        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.ACKS_CONFIG, "all");

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            RecordHeaders headers = new RecordHeaders();
            for (Map.Entry<String, String> e : ctx.toHeaderMap().entrySet()) {
                headers.add(e.getKey(), e.getValue().getBytes());
            }
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    topic, null, ctx.getClaimantId(), payloadStr, headers);
            producer.send(record).get();
        }
    }

    /**
     * Poll a topic until a message with matching X-Test-Id header is found.
     * Uses a unique consumer group per call to ensure earliest-offset reading.
     * Throws AssertionError if timeout is exceeded.
     */
    public ConsumerRecord<String, String> waitForMessage(
            String topic, String testId, Duration timeout) {

        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "harness-" + UUID.randomUUID());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "100");

        long deadline = System.currentTimeMillis() + timeout.toMillis();

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(topic));
            while (System.currentTimeMillis() < deadline) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> record : records) {
                    Header h = record.headers().lastHeader("X-Test-Id");
                    if (h != null && testId.equals(new String(h.value()))) {
                        return record;
                    }
                }
            }
        }

        throw new AssertionError(
                "Timed out after " + timeout + " waiting for Kafka message " +
                        "with X-Test-Id=" + testId + " on topic=" + topic);
    }

    /**
     * No-op in the unique-consumer-group pattern — each waitForMessage call
     * uses its own group so there are no offsets to manage.
     */
    public void clearByTestId(String topic, String testId) {
        // Intentionally empty: unique consumer group per call handles isolation
    }
}
