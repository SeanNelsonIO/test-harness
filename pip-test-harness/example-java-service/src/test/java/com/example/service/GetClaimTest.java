package com.example.service;

import com.example.harness.TestContext;
import com.example.harness.TestContextFactory;
import com.example.harness.wiremock.WireMockHarness;
import com.example.harness.wiremock.WireMockResponseTemplates;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.maciejwalkowiak.spring.wiremock.InjectWireMock;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetClaimTest extends ComponentTestBase {

    @InjectWireMock("downstream")
    private WireMockServer wireMock;

    @Test
    void getClaim_whenDownstreamReturns200_returnsClaimData() throws Exception {
        TestContext ctx = TestContextFactory.create();
        WireMockHarness harness = wireMockHarness(wireMock);

        harness.forClaimant(ctx.getClaimantId())
                .onGet("/claim/" + ctx.getClaimantId())
                .returns(WireMockResponseTemplates.claimAwarded(), 200)
                .withTestId(ctx.getTestId())
                .register();

        RestTemplate client = new RestTemplate();
        ResponseEntity<String> response = client.getForEntity(
                serviceUrl() + "/claim/" + ctx.getClaimantId(),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("AWARDED");

        harness.teardownByTestId(ctx.getTestId());
    }

    @Test
    void getClaim_whenDownstreamReturns404_returns404() throws Exception {
        TestContext ctx = TestContextFactory.create();
        WireMockHarness harness = wireMockHarness(wireMock);

        harness.forClaimant(ctx.getClaimantId())
                .onGet("/claim/" + ctx.getClaimantId())
                .returns(WireMockResponseTemplates.claimNotFound(), 404)
                .withTestId(ctx.getTestId())
                .register();

        RestTemplate client = new RestTemplate();

        assertThatThrownBy(() ->
                client.getForEntity(
                        serviceUrl() + "/claim/" + ctx.getClaimantId(),
                        String.class
                )
        ).isInstanceOf(HttpClientErrorException.NotFound.class);

        harness.teardownByTestId(ctx.getTestId());
    }
}
