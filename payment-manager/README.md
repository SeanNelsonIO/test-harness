# payment-manager

A small Spring Boot-style Java service example that demonstrates how a back-end component uses the Java harness client.

## What it shows

- `PaymentManagerComponentTest` is a service-side component test.
- The test uses `test-harness-java` as a dependency.
- It exercises the same WireMock, Kafka, and persistence operations described in the spec.

## Run

```bash
cd payment-manager
./gradlew test
```

> This repo is designed to be extracted later. In this workspace it uses `includeBuild("../test-harness-java")` so the test harness library is resolved locally.
