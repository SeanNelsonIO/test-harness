package com.example.harness;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public class TestContext {

    private final String testId;
    private final String claimantId;
    private final String nino;
    private final String correlationId;

    public TestContext(String testId, String claimantId, String nino, String correlationId) {
        this.testId = testId;
        this.claimantId = claimantId;
        this.nino = nino;
        this.correlationId = correlationId;
    }

    /**
     * Returns all context fields as HTTP/Kafka headers.
     */
    public Map<String, String> toHeaderMap() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Test-Id", testId);
        headers.put("X-Claimant-Id", claimantId);
        headers.put("X-Correlation-Id", correlationId);
        return headers;
    }

    @Override
    public String toString() {
        return "TestContext{testId='" + testId + "', claimantId='" + claimantId +
                "', nino='" + nino + "', correlationId='" + correlationId + "'}";
    }
}
