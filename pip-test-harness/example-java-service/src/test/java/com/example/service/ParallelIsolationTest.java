package com.example.service;

import com.example.harness.TestContext;
import com.example.harness.TestContextFactory;
import com.example.harness.kafka.KafkaTestHarness;
import com.example.harness.wiremock.WireMockHarness;
import com.example.service.fixtures.ClaimFixture;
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

/**
 * Proves that two tests running concurrently do not bleed data into each other.
 * Each test creates its own TestContext (unique testId) so WireMock stubs, DB rows,
 * and Kafka messages stay fully isolated without any shared state.
 */
@Execution(ExecutionMode.CONCURRENT)
class ParallelIsolationTest extends ComponentTestBase {

    @InjectWireMock("downstream")
    private WireMockServer wireMock;

    @Test
    void parallelScenario_alpha_noBleedFromBeta() throws Exception {
        runIsolatedScenario();
    }

    @Test
    void parallelScenario_beta_noBleedFromAlpha() throws Exception {
        runIsolatedScenario();
    }

    private void runIsolatedScenario() throws Exception {
        TestContext ctx = TestContextFactory.create();
        String claimantId = ClaimFixture.claimantIdFor(ctx);
        WireMockHarness wm = wireMockHarness(wireMock);

        // Programmatic stub — shows the fluent API as an alternative to file-based stubs.
        // The claimantId in the URL path is UUID-derived, so it's unique across parallel tests.
        wm.stub()
                .onGet("/claim/" + claimantId)
                .returns("{\"claimantId\":\"" + claimantId + "\",\"status\":\"AWARDED\"}", 200)
                .withTestId(ctx.getTestId())
                .register();

        RestTemplate client = new RestTemplate();

        // GET — verify WireMock stub isolation
        ResponseEntity<String> getResp = client.getForEntity(
                serviceUrl() + "/claim/" + claimantId, String.class);
        assertThat(getResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResp.getBody()).contains(claimantId);

        // POST — verify DB and Kafka isolation
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ctx.toHeaderMap().forEach(headers::set);

        ResponseEntity<String> postResp = client.postForEntity(
                serviceUrl() + "/claim",
                new HttpEntity<>(ClaimFixture.requestBody(claimantId), headers),
                String.class
        );
        assertThat(postResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // DB: rows for this testId must belong only to this claimantId
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT claimant_id FROM claims WHERE test_id = ?")) {
            ps.setString(1, ctx.getTestId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                assertThat(rs.getString("claimant_id"))
                        .as("DB row for testId %s must only contain claimantId %s",
                                ctx.getTestId(), claimantId)
                        .isEqualTo(claimantId);
            }
        }

        // Kafka: event must carry exactly this testId
        ConsumerRecord<String, String> event = kafkaTestHarness().waitForMessage(
                "claim-events", ctx.getTestId(), Duration.ofSeconds(15));
        assertThat(new String(event.headers().lastHeader("X-Test-Id").value()))
                .isEqualTo(ctx.getTestId());

        wm.teardownByTestId(ctx.getTestId());
        databaseHarness().teardown(ctx.getTestId(), "claims");
    }
}
