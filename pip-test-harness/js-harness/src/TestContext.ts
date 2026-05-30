import { v4 as uuidv4 } from 'uuid';

/**
 * Carries the unique identifiers for one test run.
 * Domain-specific IDs (claimantId, nino, etc.) belong in the service's own test fixtures.
 */
export interface TestContext {
  readonly testId: string;
  readonly correlationId: string;
  toHeaderMap(): Record<string, string>;
}

export function createTestContext(): TestContext {
  const testId = uuidv4();
  const correlationId = uuidv4();

  return {
    testId,
    correlationId,
    toHeaderMap() {
      return {
        'X-Test-Id': testId,
        'X-Correlation-Id': correlationId,
      };
    },
  };
}
