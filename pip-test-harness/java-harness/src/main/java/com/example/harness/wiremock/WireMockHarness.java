package com.example.harness.wiremock;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
     * Start building a stub scoped to a specific claimant ID.
     */
    public StubBuilder forClaimant(String claimantId) {
        return new StubBuilder(this, claimantId);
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
