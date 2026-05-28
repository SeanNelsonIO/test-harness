# test-harness-java

This is a small Java harness client that implements the shared test harness spec.

## What it provides

- `PersonaId` for minting persona-tagged IDs
- `WireMockHarness` for booting a WireMock-based test stub runtime
- `RuntimeStub` helpers to register one-off mappings
- `Events` for loading persona events and publishing them to Kafka
- `AwaitAssertions` for waiting until asynchronous state is visible
- `PersistenceHarness` for simple DB persistence verification

## Usage

In a service test:

```java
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
```
