# JS/TS Test Harness

Shared npm library providing test infrastructure for Node.js/Express services.

## How to Use

```json
{
  "devDependencies": {
    "@pip/js-harness": "file:../js-harness"
  }
}
```

Build first: `cd js-harness && npm install && npm run build`

## API

### createTestContext
```typescript
import { createTestContext } from '@pip/js-harness';
const ctx = createTestContext();
// ctx.testId, ctx.claimantId, ctx.nino, ctx.correlationId
// ctx.toHeaderMap() -> { 'X-Test-Id': ..., 'X-Claimant-Id': ..., 'X-Correlation-Id': ... }
```

### WireMockHarness
```typescript
import { WireMockHarness, ResponseTemplates } from '@pip/js-harness';
const wm = new WireMockHarness('http://localhost:8080');
await wm.stub({ method: 'GET', urlPath: '/claim/123', responseStatus: 200, responseBody: ResponseTemplates.ok({ status: 'AWARDED' }), testId: ctx.testId });
await wm.teardownByTestId(ctx.testId); // idempotent
```

### DatabaseHarness
```typescript
import { DatabaseHarness } from '@pip/js-harness';
const db = new DatabaseHarness({ host: 'localhost', port: 5432, ... });
await db.seed([{ tableName: 'claims', columns: { id: '...', test_id: ctx.testId } }]);
await db.teardown(ctx.testId, ['claims']); // idempotent
```

### PlaywrightMockHelper
```typescript
import { PlaywrightMockHelper } from '@pip/js-harness';
await PlaywrightMockHelper.mockRoute(page, '**/claim/**', 200, { status: 'AWARDED' });
await PlaywrightMockHelper.mockRouteFromContext(page, '**/claim/**', ctx, 200, { status: 'AWARDED' });
```

### Fixture Builders
```typescript
import { buildClaimant, buildClaim, buildClaimantFromContext } from '@pip/js-harness';
const claimant = buildClaimant(); // defaults
const fromCtx = buildClaimantFromContext(ctx, { firstName: 'Alice' });
```

## Extending Fixtures

```typescript
export function buildMyDomain(overrides: Partial<MyDomain> = {}): MyDomain {
  return {
    id: uuidv4(),
    status: 'PENDING',
    ...overrides,
  };
}
```
