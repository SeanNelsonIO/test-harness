package com.example.service;

import com.example.harness.TestContext;
import com.example.harness.TestContextFactory;
import com.example.harness.database.DatabaseHarness;
import com.example.harness.kafka.KafkaTestHarness;
import com.example.service.fixtures.ClaimFixture;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class PostClaimTest extends ComponentTestBase {

    @Test
    void postClaim_insertsRowInDbAndPublishesKafkaEvent() throws Exception {
        TestContext ctx = TestContextFactory.create();
        String claimantId = ClaimFixture.claimantIdFor(ctx);
        DatabaseHarness db = databaseHarness();
        KafkaTestHarness kafkaHarness = kafkaTestHarness();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ctx.toHeaderMap().forEach(headers::set);

        RestTemplate client = new RestTemplate();
        ResponseEntity<String> response = client.postForEntity(
                serviceUrl() + "/claim",
                new HttpEntity<>(ClaimFixture.requestBody(claimantId), headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Assert DB row was inserted and tagged with the test's unique testId
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT claimant_id, status, test_id FROM claims WHERE test_id = ?")) {
            ps.setString(1, ctx.getTestId());
            ResultSet rs = ps.executeQuery();
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString("claimant_id")).isEqualTo(claimantId);
            assertThat(rs.getString("status")).isEqualTo("SUBMITTED");
        }

        // Assert Kafka event carries the testId header for traceability
        ConsumerRecord<String, String> event = kafkaHarness.waitForMessage(
                "claim-events", ctx.getTestId(), Duration.ofSeconds(15));
        assertThat(event).isNotNull();
        assertThat(new String(event.headers().lastHeader("X-Test-Id").value()))
                .isEqualTo(ctx.getTestId());
        assertThat(event.value()).contains(claimantId);

        db.teardown(ctx.getTestId(), "claims");
    }
}
