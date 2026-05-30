package com.example.harness.wiremock;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fluent builder for registering WireMock stubs, scoped to a claimant ID.
 */
public class StubBuilder {

    private final WireMockHarness harness;
    private final String claimantId;
    private final ObjectMapper mapper;

    private String method;
    private String urlPath;
    private Object responseBody;
    private int status = 200;
    private String testId;

    StubBuilder(WireMockHarness harness, String claimantId) {
        this.harness = harness;
        this.claimantId = claimantId;
        this.mapper = harness.getMapper();
    }

    public StubBuilder onGet(String path) {
        this.method = "GET";
        this.urlPath = path;
        return this;
    }

    public StubBuilder onPost(String path) {
        this.method = "POST";
        this.urlPath = path;
        return this;
    }

    public StubBuilder returns(Object body, int status) {
        this.responseBody = body;
        this.status = status;
        return this;
    }

    public StubBuilder withTestId(String testId) {
        this.testId = testId;
        return this;
    }

    public void register() throws Exception {
        String bodyStr;
        if (responseBody instanceof String s) {
            bodyStr = s;
        } else {
            bodyStr = mapper.writeValueAsString(responseBody);
        }

        Map<String, Object> mapping = new LinkedHashMap<>();
        mapping.put("request", Map.of(
                "method", method,
                "urlPath", urlPath
        ));
        mapping.put("response", Map.of(
                "status", status,
                "body", bodyStr,
                "headers", Map.of("Content-Type", "application/json")
        ));
        if (testId != null) {
            mapping.put("metadata", Map.of("testId", testId));
        }

        harness.registerMapping(mapping);
    }
}
