package com.example.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.ExecutionException;

public class Events implements AutoCloseable {
    private final Path personaBase;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final KafkaSupport kafkaSupport;
    private final KafkaProducer<String, String> producer;

    public Events(String personaBasePath) {
        this.personaBase = Path.of(personaBasePath).toAbsolutePath();
        this.kafkaSupport = KafkaSupport.instance();
        this.kafkaSupport.start();
        this.producer = new KafkaProducer<>(producerProperties(kafkaSupport.getBootstrapServers()));
    }

    public void publish(String persona, String eventType, String id) {
        try {
            Path eventPath = personaBase.resolve(persona).resolve("events").resolve(eventType + ".json");
            JsonNode payload = objectMapper.readTree(eventPath.toFile());
            if (payload.isObject()) {
                ((ObjectNode) payload).put("id", id);
            }
            String value = objectMapper.writeValueAsString(payload);
            kafkaSupport.ensureTopic(eventType);
            producer.send(new ProducerRecord<>(eventType, id, value)).get();
            System.out.printf("[harness] published event %s for persona=%s id=%s%n", eventType, persona, id);
        } catch (IOException | InterruptedException | ExecutionException e) {
            throw new RuntimeException("Failed to publish event", e);
        }
    }

    private Properties producerProperties(String bootstrapServers) {
        Properties props = new Properties();
        props.put("bootstrap.servers", bootstrapServers);
        props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.put("acks", "all");
        return props;
    }

    @Override
    public void close() {
        producer.close();
        kafkaSupport.close();
    }
}
