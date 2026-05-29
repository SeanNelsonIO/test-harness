# Example Java Spring Boot Service

Demonstrates the Java harness in a real component test setup.

## Running Tests

```bash
# From monorepo root (installs java-harness first):
mvn install

# Or from this directory (java-harness must already be installed):
mvn test
```

Requires: Java 17, Maven 3.9+, Docker

## What the Tests Do

- **GetClaimTest**: Tests `GET /claim/{claimantId}` against a WireMock-stubbed downstream API
- **PostClaimTest**: Tests `POST /claim` — verifies DB insertion and Kafka event with testId headers
- **ParallelIsolationTest**: Two tests run concurrently, each with a unique TestContext — verifies no data bleed

## Test Infrastructure

Managed automatically by Testcontainers + wiremock-spring-boot:
- PostgreSQL 16 (alpine) container
- Kafka (confluentinc/cp-kafka:7.6.1) container  
- WireMock server (via @EnableWireMock annotation)

## Endpoints

- `GET /claim/{claimantId}` — proxies to `${downstream.base-url}/claim/{claimantId}`
- `POST /claim` — body: `{"claimantId":"...","nino":"..."}`, headers: X-Test-Id required for test isolation
