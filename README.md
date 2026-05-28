# Test Harness Proof of Concept

This workspace contains a proof-of-concept for a language-agnostic test harness framework.

## Workspace layout

- `test-harness-spec/` — shared spec and persona conventions.
- `test-harness-java/` — thin Java harness client library.
- `test-harness-js/` — thin JavaScript harness client library.
- `payment-manager/` — Spring Boot-style Java service example.
- `front-end-service/` — Node.js service example.
- `domain-tests/` — Playwright-style domain test example.

## What this POC demonstrates

- A single shared spec as the source of truth.
- Two thin language-specific harness clients.
- Example consumer repos using the same harness operations.
- Persona data that can later be extracted into separate repos.

## Run locally

### Java examples

From the repo root:

```bash
cd payment-manager
./gradlew test
```

If `./gradlew` is not available, use your installed Gradle:

```bash
gradle test
```

### JavaScript examples

From the repo root:

```bash
npm install
npm run test-js
npm run test-frontend
npm run test-domain
```

Or run all JS examples together:

```bash
npm run test-all-js
```

### One-command run

If your machine has Node and Gradle installed, you can run everything from the workspace root:

```bash
./run-all.sh
```

### Notes

- `test-harness-js` and the example JS repos are configured as npm workspaces.
- `front-end-service` and `domain-tests` depend on `test-harness-js` via local package references.
- `payment-manager` depends on `test-harness-java` via Gradle `includeBuild`.

## Next steps

1. Extract each folder into its own repo/package when the APIs are stable.
2. Replace the stubbed `WireMockHarness` and `RuntimeStub` implementations with real WireMock/Testcontainers integration.
3. Add actual Kafka or message-bus support for `Events.publish` and real persistence checks for `AwaitAssertions`.
4. Add schema validation in both Java and JavaScript harnesses against `test-harness-spec/runtime-stub-schema.json`.
5. Build a real persona loader that maps persona tags to mounted WireMock `__files` fixtures.

## Considerations going forward

- Keep the spec data-only and language-neutral.
- Make the client APIs matching across Java and JS so tests can be ported easily.
- Standardize persona directory layout and path resolution across repos.
- Decide whether the harness should own lifecycle management for containers and brokers.
- Add CI jobs for both Java and JavaScript examples.
- Document versioning for the spec, client libraries, and WireMock image.
- Avoid process-cwd-relative paths in production code; prefer config-driven base paths.
- Ensure tests remain lightweight by keeping harness operations simple and declarative.
