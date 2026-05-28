package com.example.harness;

import org.everit.json.schema.Schema;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.InputStream;

public final class JsonSchemaValidator {
    private static final Schema SCHEMA = loadSchema();

    private JsonSchemaValidator() {
    }

    public static void validate(String json) {
        JSONObject raw = new JSONObject(new JSONTokener(json));
        SCHEMA.validate(raw);
    }

    private static Schema loadSchema() {
        try (InputStream stream = JsonSchemaValidator.class.getResourceAsStream("/runtime-stub-schema.json")) {
            if (stream == null) {
                throw new IllegalStateException("runtime-stub-schema.json resource is missing");
            }
            JSONObject schemaObject = new JSONObject(new JSONTokener(stream));
            return SchemaLoader.load(schemaObject);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load runtime stub schema", e);
        }
    }
}
