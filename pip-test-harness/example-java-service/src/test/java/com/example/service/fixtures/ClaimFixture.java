package com.example.service.fixtures;

import com.example.harness.TestContext;

import java.util.UUID;

/**
 * Generates domain identifiers for the claims service in tests.
 * Lives in the service repo — not the shared harness — because claimantId is specific to this domain.
 */
public class ClaimFixture {

    private ClaimFixture() {}

    /** Derives a stable claimantId from the test's unique testId. */
    public static String claimantIdFor(TestContext ctx) {
        return "CLM-" + ctx.getTestId().replace("-", "").substring(0, 8);
    }

    /** Generates a random valid-format claimantId for one-off use. */
    public static String randomClaimantId() {
        return "CLM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    /** Minimal claim request body JSON for a POST /claim. */
    public static String requestBody(String claimantId) {
        return String.format("{\"claimantId\":\"%s\"}", claimantId);
    }
}
