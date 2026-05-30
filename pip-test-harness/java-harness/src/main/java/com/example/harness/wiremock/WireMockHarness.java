package com.example.harness.wiremock;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Wraps the WireMock admin HTTP API for test stub management.
 * Connect it to a running WireMock instance (e.g. started by wiremock-spring-boot).
 */
public class WireMockHarness {

    private final String baseUrl;
    private final HttpClient http;
    private final ObjectMapper mapper;

    public WireMockHarness(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
    }

    /**
     * Start building a stub programmatically.
     *
     * <pre>
     * harness.stub()
     *     .onGet("/claim/" + claimantId)
     *     .returns(body, 200)
     *     .withTestId(ctx.getTestId())
     *     .register();
     * </pre>
     */
    public StubBuilder stub() {
        return new StubBuilder(this);
    }

    /**
     * Register a stub from a classpath JSON file. Placeholders in the file using
     * {@code {{key}}} syntax are replaced with the values from {@code vars}.
     * The testId is automatically injected into the stub metadata for later teardown.
     *
     * <p>Example stub file (src/test/resources/stubs/get-claim-awarded.json):
     * <pre>
     * {
     *   "request": { "method": "GET", "urlPath": "/claim/{{claimantId}}" },
     *   "response": { "status": 200, "jsonBody": { "status": "AWARDED" },
     *                 "headers": { "Content-Type": "application/json" } }
     * }
     * </pre>
     *
     * @param classpathResource path relative to the classpath root, e.g. {@code "stubs/get-claim-awarded.json"}
     * @param testId            the current test's unique ID — added to stub metadata for teardown
     * @param vars              placeholder values, e.g. {@code Map.of("claimantId", "CLM-abc123")}
     */
    public void registerFromFile(String classpathResource, String testId, Map<String, String> vars) throws Exception {
        InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(classpathResource);
        if (in == null) {
            throw new IllegalArgumentException("Stub file not found on classpath: " + classpathResource);
        }
        String template = new String(in.readAllBytes(), StandardCharsets.UTF_8);

        // Substitute {{key}} placeholders
        String resolved = template;
        resolved = resolved.replace("{{testId}}", testId);
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            resolved = resolved.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }

        // Parse and inject testId into metadata
        @SuppressWarnings("unchecked")
        Map<String, Object> mapping = mapper.readValue(resolved, Map.class);
        mapping.put("metadata", Map.of("testId", testId));

        registerMapping(mapping);
    }

    /**
     * Delete all stubs whose metadata contains the given testId.
     * Idempotent — safe to call even if no stubs match.
     */
    public void teardownByTestId(String testId) throws Exception {
        HttpRequest listReq = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/__admin/mappings"))
                .GET()
                .build();
        HttpResponse<String> listResp = http.send(listReq, HttpResponse.BodyHandlers.ofString());

        @SuppressWarnings("unchecked")
        Map<String, Object> parsed = mapper.readValue(listResp.body(), Map.class);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mappings = (List<Map<String, Object>>) parsed.get("mappings");

        if (mappings == null) return;

        for (Map<String, Object> m : mappings) {
            @SuppressWarnings("unchecked")
            Map<String, Object> metadata = (Map<String, Object>) m.get("metadata");
            if (metadata != null && testId.equals(metadata.get("testId"))) {
                String id = (String) m.get("id");
                HttpRequest delReq = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/__admin/mappings/" + id))
                        .DELETE()
                        .build();
                http.send(delReq, HttpResponse.BodyHandlers.ofString());
            }
        }
    }

    void registerMapping(Map<String, Object> mapping) throws Exception {
        String body = mapper.writeValueAsString(mapping);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/__admin/mappings"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 201) {
            throw new RuntimeException("WireMock stub registration failed [" +
                    resp.statusCode() + "]: " + resp.body());
        }
    }

    ObjectMapper getMapper() {
        return mapper;
    }
}
