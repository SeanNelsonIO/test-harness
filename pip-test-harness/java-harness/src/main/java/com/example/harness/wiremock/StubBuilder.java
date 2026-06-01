package com.example.harness.wiremock;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fluent builder for registering WireMock stubs programmatically.
 *
 * <pre>
 * harness.stub()
 *     .onGet("/claim/" + claimantId)
 *     .returns("{\"status\":\"AWARDED\"}", 200)
 *     .withTestId(ctx.getTestId())
 *     .register();
 * </pre>
 */
public class StubBuilder {

    private final WireMockHarness harness;
    private final ObjectMapper mapper;

    private String method;
    private String urlPath;
    private Object responseBody;
    private int status = 200;
    private String testId;

    StubBuilder(WireMockHarness harness) {
        this.harness = harness;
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

    public StubBuilder onPut(String path) {
        this.method = "PUT";
        this.urlPath = path;
        return this;
    }

    public StubBuilder returns(Object body, int status) {
        this.responseBody = body;
        this.status = status;
        return this;
    }

    /** Tags this stub with a testId so it can be cleaned up via teardownByTestId. */
    public StubBuilder withTestId(String testId) {
        this.testId = testId;
        return this;
    }

    public void register() throws Exception {
        String bodyStr = responseBody instanceof String
                ? (String) responseBody
                : mapper.writeValueAsString(responseBody);

        Map<String, Object> mapping = new LinkedHashMap<>();
        mapping.put("request", Map.of("method", method, "urlPath", urlPath));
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
