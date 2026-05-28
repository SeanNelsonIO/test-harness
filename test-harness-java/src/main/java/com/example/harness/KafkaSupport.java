package com.example.harness;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.ExecutionException;

public class KafkaSupport implements AutoCloseable {
    private static final KafkaSupport INSTANCE = new KafkaSupport();
    private static final String KAFKA_IMAGE = "confluentinc/cp-kafka:8.8.0";

    private final KafkaContainer kafkaContainer;
    private KafkaProducer<String, String> producer;
    private boolean started = false;

    private KafkaSupport() {
        this.kafkaContainer = new KafkaContainer(DockerImageName.parse(KAFKA_IMAGE));
    }

    public static KafkaSupport instance() {
        return INSTANCE;
    }

    public synchronized void start() {
        if (!started) {
            kafkaContainer.start();
            producer = new KafkaProducer<>(producerProperties(getBootstrapServers()));
            started = true;
        }
    }

    public String getBootstrapServers() {
        if (!started) {
            throw new IllegalStateException("KafkaSupport must be started before getting bootstrap servers");
        }
        return kafkaContainer.getBootstrapServers();
    }

    public void ensureTopic(String topic) {
        try (AdminClient admin = AdminClient.create(adminProperties())) {
            admin.createTopics(Collections.singleton(new NewTopic(topic, 1, (short) 1))).all().get();
        } catch (ExecutionException e) {
            if (!e.getCause().getMessage().contains("already exists")) {
                throw new RuntimeException("Failed to create Kafka topic", e);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to create Kafka topic", e);
        }
    }

    public void send(String topic, String key, String value) {
        try {
            producer.send(new org.apache.kafka.clients.producer.ProducerRecord<>(topic, key, value)).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException("Failed to send Kafka record", e);
        }
    }

    public Consumer<String, String> createConsumer(String groupId) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        return new KafkaConsumer<>(props);
    }

    private Properties producerProperties(String bootstrapServers) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        return props;
    }

    private Properties adminProperties() {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, getBootstrapServers());
        return props;
    }

    @Override
    public void close() {
        if (producer != null) {
            producer.close();
        }
        if (started) {
            kafkaContainer.stop();
        }
    }
}
