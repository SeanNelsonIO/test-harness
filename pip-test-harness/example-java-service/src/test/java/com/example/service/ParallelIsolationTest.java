package com.example.service;

import com.example.harness.TestContext;
import com.example.harness.TestContextFactory;
import com.example.harness.kafka.KafkaTestHarness;
import com.example.harness.wiremock.WireMockHarness;
import com.example.harness.wiremock.WireMockResponseTemplates;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.maciejwalkowiak.spring.wiremock.InjectWireMock;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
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

@Execution(ExecutionMode.CONCURRENT)
class ParallelIsolationTest extends ComponentTestBase {

    @InjectWireMock("downstream")
    private WireMockServer wireMock;

    @Test
    void parallelScenario_contextAlpha_noDataBleedFromBeta() throws Exception {
        runIsolatedScenario();
    }

    @Test
    void parallelScenario_contextBeta_noDataBleedFromAlpha() throws Exception {
        runIsolatedScenario();
    }

    private void runIsolatedScenario() throws Exception {
        TestContext ctx = TestContextFactory.create();
        WireMockHarness wm = wireMockHarness(wireMock);
        KafkaTestHarness kafkaHarness = kafkaTestHarness();

        // Register GET stub for this context's unique claimant ID
        wm.forClaimant(ctx.getClaimantId())
                .onGet("/claim/" + ctx.getClaimantId())
                .returns(WireMockResponseTemplates.claimAwarded(), 200)
                .withTestId(ctx.getTestId())
                .register();

        RestTemplate client = new RestTemplate();

        // Test 1 scenario: GET claim
        ResponseEntity<String> getResp = client.getForEntity(
                serviceUrl() + "/claim/" + ctx.getClaimantId(),
                String.class
        );
        assertThat(getResp.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Test 3 scenario: POST claim
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ctx.toHeaderMap().forEach(headers::set);

        String body = String.format(
                "{\"claimantId\":\"%s\",\"nino\":\"%s\"}",
                ctx.getClaimantId(), ctx.getNino()
        );
        ResponseEntity<String> postResp = client.postForEntity(
                serviceUrl() + "/claim",
                new HttpEntity<>(body, headers),
                String.class
        );
        assertThat(postResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Assert DB isolation: only rows for THIS testId contain THIS claimantId
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT claimant_id FROM claims WHERE test_id = ?")) {
            ps.setString(1, ctx.getTestId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                assertThat(rs.getString("claimant_id"))
                        .as("DB row for testId %s must belong to claimantId %s",
                                ctx.getTestId(), ctx.getClaimantId())
                        .isEqualTo(ctx.getClaimantId());
            }
        }

        // Assert Kafka isolation: message must carry THIS testId
        ConsumerRecord<String, String> event = kafkaHarness.waitForMessage(
                "claim-events", ctx.getTestId(), Duration.ofSeconds(15));
        assertThat(new String(event.headers().lastHeader("X-Test-Id").value()))
                .isEqualTo(ctx.getTestId());

        // Teardown only this test's data
        wm.teardownByTestId(ctx.getTestId());
        databaseHarness().teardown(ctx.getTestId(), "claims");
    }
}
