package com.example.harness.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Validates that a WireMock stub file still matches the behaviour of the real service.
 *
 * <p>Use this in a CI step (tagged @Tag("contract")) that runs against a deployed environment.
 * The test is skipped when the real service URL is not configured, so it never breaks local runs.
 *
 * <pre>
 * &#64;Test
 * &#64;Tag("contract")
 * void getClaimAwardedStub_matchesRealService() throws Exception {
 *     String realUrl = System.getenv("DOWNSTREAM_BASE_URL");
 *     Assumptions.assumeTrue(realUrl != null, "Skipped — DOWNSTREAM_BASE_URL not set");
 *
 *     StubContractValidator.ofClasspathResource("stubs/get-claim-awarded.json")
 *         .againstBaseUrl(realUrl)
 *         .withVar("claimantId", "CLM-contract-check")
 *         .validate();
 * }
 * </pre>
 *
 * <h2>What it checks</h2>
 * <ul>
 *   <li>HTTP status code matches</li>
 *   <li>Every field present in the stub response body is present in the real response body
 *       (subset match — real service may return extra fields)</li>
 * </ul>
 */
public class StubContractValidator {

    private final String stubJson;
    private String baseUrl;
    private final Map<String, String> vars;
    private final ObjectMapper mapper = new ObjectMapper();

    private StubContractValidator(String stubJson, Map<String, String> vars) {
        this.stubJson = stubJson;
        this.vars = vars;
    }

    /** Load a stub from the test classpath, e.g. {@code "stubs/get-claim-awarded.json"}. */
    public static Builder ofClasspathResource(String resource) throws Exception {
        InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource);
        if (in == null) {
            throw new IllegalArgumentException("Stub file not found on classpath: " + resource);
        }
        return new Builder(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }

    /** Load a stub directly from a JSON string. */
    public static Builder ofJson(String json) {
        return new Builder(json);
    }

    public static class Builder {
        private final String stubJson;
        private String baseUrl;
        private final Map<String, String> vars = new java.util.LinkedHashMap<>();

        Builder(String stubJson) {
            this.stubJson = stubJson;
        }

        public Builder againstBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder withVar(String key, String value) {
            vars.put(key, value);
            return this;
        }

        public Builder withVars(Map<String, String> vars) {
            this.vars.putAll(vars);
            return this;
        }

        public void validate() throws Exception {
            StubContractValidator v = new StubContractValidator(stubJson, vars);
            v.baseUrl = baseUrl;
            v.validate();
        }
    }

    private void validate() throws Exception {
        // Resolve placeholders
        String resolved = stubJson;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            resolved = resolved.replace("{{" + e.getKey() + "}}", e.getValue());
        }

        JsonNode stub = mapper.readTree(resolved);
        JsonNode request = stub.get("request");
        JsonNode expectedResponse = stub.get("response");

        String method = request.get("method").asText();
        String urlPath = request.has("urlPath")
                ? request.get("urlPath").asText()
                : request.get("url").asText();
        int expectedStatus = expectedResponse.get("status").asInt();

        // Make request to real service
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + urlPath));

        switch (method) {
            case "GET" -> reqBuilder.GET();
            case "DELETE" -> reqBuilder.DELETE();
            default -> throw new UnsupportedOperationException("Method not supported by validator: " + method);
        }

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> realResponse = client.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());

        List<String> failures = new ArrayList<>();

        // Check status
        if (realResponse.statusCode() != expectedStatus) {
            failures.add(String.format("Status mismatch: stub expects %d, real service returned %d",
                    expectedStatus, realResponse.statusCode()));
        }

        // Check response body fields (subset match)
        JsonNode expectedBody = expectedResponse.has("jsonBody")
                ? expectedResponse.get("jsonBody")
                : mapper.readTree(expectedResponse.path("body").asText("{}"));

        if (expectedBody != null && !expectedBody.isEmpty()) {
            JsonNode realBody = mapper.readTree(realResponse.body());
            checkSubset(expectedBody, realBody, "", failures);
        }

        if (!failures.isEmpty()) {
            throw new AssertionError("Stub contract violations for " + method + " " + urlPath + ":\n  - "
                    + String.join("\n  - ", failures));
        }
    }

    private void checkSubset(JsonNode expected, JsonNode actual, String path, List<String> failures) {
        expected.fields().forEachRemaining(entry -> {
            String fieldPath = path.isEmpty() ? entry.getKey() : path + "." + entry.getKey();
            if (!actual.has(entry.getKey())) {
                failures.add("Field missing in real response: " + fieldPath);
            } else if (entry.getValue().isObject()) {
                checkSubset(entry.getValue(), actual.get(entry.getKey()), fieldPath, failures);
            }
        });
    }
}
