package com.example.harness;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class HarnessExampleTest {

    @Test
    void examplePersonaFlow() {
        String id = PersonaId.id("bob");
        WireMockHarness harness = WireMockHarness.create("../test-harness-spec/personas");
        harness.start();
        harness.usePersona("bob");

        RuntimeStub stub = new RuntimeStub("bob");
        stub.citizenApi(id).returns(503);

        Events.publish("bob", "award-granted", id);
        AwaitAssertions.consumed("payment-scheduled", id);
        AwaitAssertions.persisted("schedules", id);

        assertNotNull(id);
    }
}
