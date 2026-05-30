package com.example.service;

import com.example.harness.contract.StubContractValidator;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.util.Map;

/**
 * Validates that the WireMock stub files in src/test/resources/stubs/ still match
 * the real downstream service's behaviour.
 *
 * These tests are tagged "contract" and are skipped in normal local/CI runs.
 * Run them by pointing at a live downstream environment:
 *
 *   DOWNSTREAM_BASE_URL=https://downstream.example.com mvn test -Dgroups=contract
 *
 * What happens if a stub drifts:
 *   - The test fails with a diff showing which fields or status codes changed.
 *   - The team updates the stub JSON and re-runs to confirm alignment.
 *   - No code changes are needed in the test itself — only the JSON file.
 *
 * This is intentionally lightweight: it does not require SCC or Pact.
 * For richer bi-directional contract enforcement, those tools can be adopted
 * alongside this validator without replacing it.
 */
@Tag("contract")
class StubContractValidationTest {

    private static final String ENV_VAR = "DOWNSTREAM_BASE_URL";

    @Test
    void getClaimAwardedStub_matchesRealService() throws Exception {
        String realUrl = System.getenv(ENV_VAR);
        Assumptions.assumeTrue(realUrl != null,
                "Skipped — set " + ENV_VAR + " to run contract validation");

        // Use a known claimantId that exists in the target environment
        String claimantId = System.getenv().getOrDefault("CONTRACT_CLAIMANT_ID", "CLM-contract01");

        StubContractValidator.ofClasspathResource("stubs/get-claim-awarded.json")
                .againstBaseUrl(realUrl)
                .withVar("claimantId", claimantId)
                .validate();
    }

    @Test
    void getClaimNotFoundStub_matchesRealService() throws Exception {
        String realUrl = System.getenv(ENV_VAR);
        Assumptions.assumeTrue(realUrl != null,
                "Skipped — set " + ENV_VAR + " to run contract validation");

        StubContractValidator.ofClasspathResource("stubs/get-claim-not-found.json")
                .againstBaseUrl(realUrl)
                .withVar("claimantId", "CLM-doesnotexist")
                .validate();
    }
}
