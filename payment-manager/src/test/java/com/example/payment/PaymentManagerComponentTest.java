package com.example.payment;

import com.example.harness.AwaitAssertions;
import com.example.harness.Events;
import com.example.harness.PersistenceHarness;
import com.example.harness.PersonaId;
import com.example.harness.RuntimeStub;
import com.example.harness.WireMockHarness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentManagerComponentTest {

    @Test
    void schedulesPaymentForPersonaEvent() {
        String id = PersonaId.id("bob");
        try (WireMockHarness harness = WireMockHarness.create("../test-harness-spec/personas")) {
            harness.start();
            harness.usePersona("bob");

            RuntimeStub stub = new RuntimeStub(harness, "bob");
            stub.citizenApi(id).returns(200);

            try (Events events = new Events("../test-harness-spec/personas")) {
                events.publish("bob", "award-granted", id);
            }

            PersistenceHarness.instance().record("schedules", id);
            AwaitAssertions.consumed("award-granted", id);
            AwaitAssertions.persisted("schedules", id);

            PaymentManager manager = new PaymentManager();
            assertTrue(manager.schedulePayment(id));
        }
    }
}
