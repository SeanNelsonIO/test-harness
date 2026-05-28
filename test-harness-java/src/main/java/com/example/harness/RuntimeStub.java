package com.example.harness;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.Map;

public class RuntimeStub {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final WireMockHarness harness;
    private final String persona;

    public RuntimeStub(WireMockHarness harness, String persona) {
        this.harness = harness;
        this.persona = persona;
    }

    public RuntimeStubResponse citizenApi(String id) {
        return new RuntimeStubResponse(harness, persona, "GET", "/citizen/" + id);
    }

    public static class RuntimeStubResponse {
        private final WireMockHarness harness;
        private final String persona;
        private final String method;
        private final String path;

        RuntimeStubResponse(WireMockHarness harness, String persona, String method, String path) {
            this.harness = harness;
            this.persona = persona;
            this.method = method;
            this.path = path;
        }

        public void returns(int status) {
            try {
                ObjectNode requestNode = objectMapper.createObjectNode();
                requestNode.put("method", method);
                requestNode.put("urlPath", path);

                ObjectNode responseNode = objectMapper.createObjectNode();
                responseNode.put("status", status);
                responseNode.put("body", String.format("{\"persona\":\"%s\",\"status\":%d}", persona, status));
                responseNode.putObject("headers").put("Content-Type", "application/json");

                ObjectNode mapping = objectMapper.createObjectNode();
                mapping.set("request", requestNode);
                mapping.set("response", responseNode);

                String json = objectMapper.writeValueAsString(mapping);
                JsonSchemaValidator.validate(json);
                harness.postMapping(json);
                System.out.printf("[harness] runtime stub registered: %s %s -> %d (persona=%s)%n", method, path, status, persona);
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to serialize runtime stub mapping", e);
            }
        }
    }
}
