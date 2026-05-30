package com.example.service;

import com.example.harness.TestContext;
import com.example.harness.TestContextFactory;
import com.example.harness.wiremock.WireMockHarness;
import com.example.service.fixtures.ClaimFixture;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.maciejwalkowiak.spring.wiremock.InjectWireMock;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Component tests for GET /claim/{claimantId}.
 *
 * Stubs are loaded from JSON files in src/test/resources/stubs/.
 * QA can edit those files without touching test code.
 */
class GetClaimTest extends ComponentTestBase {

    @InjectWireMock("downstream")
    private WireMockServer wireMock;

    @Test
    void getClaim_whenDownstreamReturns200_returnsClaimData() throws Exception {
        TestContext ctx = TestContextFactory.create();
        String claimantId = ClaimFixture.claimantIdFor(ctx);
        WireMockHarness wm = wireMockHarness(wireMock);

        // Load stub from file — QA edits stubs/get-claim-awarded.json, not this test
        wm.registerFromFile("stubs/get-claim-awarded.json", ctx.getTestId(),
                Map.of("claimantId", claimantId));

        try {
            RestTemplate client = new RestTemplate();
            ResponseEntity<String> response = client.getForEntity(
                    serviceUrl() + "/claim/" + claimantId, String.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).contains("AWARDED");
        } finally {
            wm.teardownByTestId(ctx.getTestId());
        }
    }

    @Test
    void getClaim_whenDownstreamReturns404_returns404() throws Exception {
        TestContext ctx = TestContextFactory.create();
        String claimantId = ClaimFixture.claimantIdFor(ctx);
        WireMockHarness wm = wireMockHarness(wireMock);

        wm.registerFromFile("stubs/get-claim-not-found.json", ctx.getTestId(),
                Map.of("claimantId", claimantId));

        try {
            RestTemplate client = new RestTemplate();
            assertThatThrownBy(() ->
                    client.getForEntity(serviceUrl() + "/claim/" + claimantId, String.class))
                    .isInstanceOf(HttpClientErrorException.NotFound.class);
        } finally {
            wm.teardownByTestId(ctx.getTestId());
        }
    }
}
