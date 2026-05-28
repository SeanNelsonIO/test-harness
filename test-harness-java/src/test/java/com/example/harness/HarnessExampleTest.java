package com.example.harness;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class HarnessExampleTest {

    @Test
    void examplePersonaFlow() {
        String id = PersonaId.id("bob");
        try (WireMockHarness harness = WireMockHarness.create("../test-harness-spec/personas")) {
            harness.start();
            harness.usePersona("bob");

            RuntimeStub stub = new RuntimeStub(harness, "bob");
            stub.citizenApi(id).returns(503);

            try (Events events = new Events("../test-harness-spec/personas")) {
                events.publish("bob", "award-granted", id);
            }

            PersistenceHarness.instance().record("schedules", id);
            AwaitAssertions.consumed("award-granted", id);
            AwaitAssertions.persisted("schedules", id);
        }
        assertNotNull(id);
    }
}
