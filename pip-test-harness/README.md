# PIP Test Harness

A monorepo providing shared test harness libraries and example services for a government benefits (PIP) claims processing system.

## Structure

```
pip-test-harness/
├── java-harness/          # Shared Maven library for Java Spring Boot services
├── js-harness/            # Shared npm/TypeScript library for Node.js services
├── example-java-service/  # Spring Boot example with component tests
└── example-node-service/  # Express example with Jest/Playwright tests
```

## Architecture

### The TestContext Pattern

Every test creates a `TestContext` at the start:

**Java:**
```java
TestContext ctx = TestContextFactory.create();
// ctx.getTestId()      — UUID, used to tag all test data
// ctx.getClaimantId()  — CLM-{uuid}, unique claimant for this test
// ctx.getNino()        — AB123456C format, randomly generated
// ctx.toHeaderMap()    — Map of X-Test-Id, X-Claimant-Id, X-Correlation-Id
```

**TypeScript:**
```typescript
const ctx = createTestContext();
// ctx.testId, ctx.claimantId, ctx.nino, ctx.correlationId
// ctx.toHeaderMap() — same headers object
```

The `testId` is threaded through:
- WireMock stub metadata (for targeted teardown)
- Kafka message headers (for targeted assertion)
- Database `test_id` column (for targeted teardown)
- HTTP request headers (for propagation)

This enables full parallel test isolation: two tests running simultaneously each have unique IDs, so DB rows, Kafka messages, and WireMock stubs never conflict.

## Quick Start

### Java

```bash
# Build and install java-harness, then run example service tests
cd pip-test-harness
mvn install

# Or step-by-step:
mvn install -pl java-harness
mvn test -pl example-java-service
```

Requires: Java 17, Maven 3.9+, Docker (for Testcontainers)

### Node.js

```bash
# Build js-harness first
cd js-harness
npm install
npm run build

# Then install and test example node service
cd ../example-node-service
npm install
npx playwright install chromium   # one-time browser download
npm test
```

Requires: Node.js 20+, Docker (for Testcontainers PostgreSQL + WireMock)

## Adding a New Service

### Java Service

1. Add `java-harness` as a `test` dependency in your `pom.xml`
2. Extend `ComponentTestBase` (or copy its `@SpringBootTest` + `@Testcontainers` setup)
3. Use `TestContextFactory.create()` at the start of each test
4. Use `WireMockHarness`, `DatabaseHarness`, `KafkaTestHarness` with the context
5. Call teardown in `@AfterEach`

### Node.js Service

1. Add `@pip/js-harness` as a dev dependency: `"@pip/js-harness": "file:../js-harness"`
2. Import `createTestContext`, `WireMockHarness`, `DatabaseHarness` from `@pip/js-harness`
3. Use the same `globalSetup`/`globalTeardown` pattern for infrastructure
4. Thread `ctx.toHeaderMap()` through all HTTP calls

## Key Design Decisions

- **testId not claimantId** is the isolation key — claimantId can be shared across services; testId is unique per test run
- **WireMock stub teardown by metadata** — avoids `afterEach(reset)` which breaks parallel tests sharing a WireMock instance
- **Kafka consumer unique group + earliest offset** — ensures `waitForMessage` finds messages even if produced before the consumer subscribed
- **Static Testcontainers** — containers are shared across test classes in the same JVM for speed; Spring context caching does the rest
