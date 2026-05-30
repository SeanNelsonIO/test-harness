# Example Node.js Express Service

Demonstrates the JS harness in a real component test setup.

## Running Tests

```bash
# From js-harness first:
cd ../js-harness && npm install && npm run build

# Then:
cd example-node-service
npm install
npx playwright install chromium   # first time only
npm test
```

Requires: Node.js 20+, Docker (for Testcontainers PostgreSQL and WireMock)

## What the Tests Do

- **GetClaim.test.ts**: Tests `GET /claim/:claimantId` against WireMock (200 and 404 scenarios)
- **PostClaim.test.ts**: Tests `POST /claim` — verifies DB row inserted with test_id
- **PlaywrightClaim.test.ts**: Playwright browser test against the running Express app
- **ParallelIsolation.test.ts**: Two scenarios with different TestContext instances — verifies isolation

## Test Infrastructure

Started in `globalSetup.ts` via Testcontainers:
- PostgreSQL 16 (alpine) container
- WireMock 3.5.4 container
- Express app on port 3000

## Endpoints

- `GET /claim/:claimantId` — proxies to downstream, returns JSON
- `POST /claim` — persists to PostgreSQL, returns 201 with claim ID
- `GET /ui/claim/:claimantId` — returns HTML page (for Playwright tests)
