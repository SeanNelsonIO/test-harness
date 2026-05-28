# test-harness-java

This is a small Java harness client that implements the shared test harness spec.

## What it provides

- `PersonaId` for minting persona-tagged IDs
- `WireMockHarness` for booting a WireMock-based test stub runtime
- `RuntimeStub` helpers to register one-off mappings
- `Events` for loading persona events and publishing them
- `AwaitAssertions` for waiting until asynchronous state is visible

## Usage

In a service test:

```java
String id = PersonaId.id("bob");
WireMockHarness harness = WireMockHarness.create("../test-harness-spec/personas");
harness.start();
harness.usePersona("bob");
Events.publish("bob", "award-granted", id);
AwaitAssertions.consumed("payment-scheduled", id);
```
