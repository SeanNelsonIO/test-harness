# test-harness-js

This package provides a lightweight JavaScript harness client for the shared spec.

## API

- `personaId(tag)` — mint a test-friendly persona ID
- `WireMockHarness` — boot a WireMock container and load persona fixtures
- `RuntimeStubs` — create runtime WireMock-style stubs
- `Events` — publish persona events to Kafka
- `AwaitAssertions` — await async outcomes in tests
- `PersistenceStore` — persist and validate test-driven records

## Requirements

- Docker is required for WireMock container workloads.
- A Kafka broker is required for `Events.publish` and `AwaitAssertions.consumed`.
- Set `KAFKA_BOOTSTRAP_SERVERS` if your Kafka broker is not running on `localhost:9092`.

## Run the sample

```bash
cd test-harness-js
npm install
npm test
```

If you need a local Kafka broker for the sample, set:

```bash
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
```
