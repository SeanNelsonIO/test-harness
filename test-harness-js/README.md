# test-harness-js

This package provides a lightweight JavaScript harness client for the shared spec.

## API

- `personaId(tag)` — mint a test-friendly persona ID
- `WireMockHarness` — boot the stub runtime and load persona fixtures
- `RuntimeStubs` — create runtime WireMock-style stubs
- `Events.publish(persona, eventType, id)` — load a persona event payload and publish it
- `AwaitAssertions` — await async outcomes in tests

## Run the sample

```bash
cd test-harness-js
npm install
npm test
```
