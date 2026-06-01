package com.example.harness;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Carries the unique identifiers for one test run.
 * Domain-specific IDs (claimantId, nino, etc.) belong in the service's own test fixtures.
 */
@Getter
public class TestContext {

    private final String testId;
    private final String correlationId;

    public TestContext(String testId, String correlationId) {
        this.testId = testId;
        this.correlationId = correlationId;
    }

    /**
     * Minimal set of headers that every service should propagate downstream.
     * Services may add their own domain headers on top of these.
     */
    public Map<String, String> toHeaderMap() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Test-Id", testId);
        headers.put("X-Correlation-Id", correlationId);
        return headers;
    }

    @Override
    public String toString() {
        return "TestContext{testId='" + testId + "', correlationId='" + correlationId + "'}";
    }
}
