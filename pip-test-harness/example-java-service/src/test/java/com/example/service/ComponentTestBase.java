package com.example.service;

import com.example.harness.database.DatabaseHarness;
import com.example.harness.kafka.KafkaTestHarness;
import com.example.harness.wiremock.WireMockHarness;
import com.maciejwalkowiak.spring.wiremock.ConfigureWireMock;
import com.maciejwalkowiak.spring.wiremock.EnableWireMock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import javax.sql.DataSource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@EnableWireMock({
        @ConfigureWireMock(name = "downstream", property = "downstream.base-url")
})
public abstract class ComponentTestBase {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("claims")
            .withUsername("claims")
            .withPassword("claims");

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @LocalServerPort
    protected int port;

    @Autowired
    protected DataSource dataSource;

    protected WireMockHarness wireMockHarness(com.github.tomakehurst.wiremock.WireMockServer server) {
        return new WireMockHarness(server.baseUrl());
    }

    protected DatabaseHarness databaseHarness() {
        return new DatabaseHarness(dataSource);
    }

    protected KafkaTestHarness kafkaTestHarness() {
        return new KafkaTestHarness(kafka.getBootstrapServers());
    }

    protected String serviceUrl() {
        return "http://localhost:" + port;
    }
}
